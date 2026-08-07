package io.github.ralfdomingues.structify.service.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.dominio.material.MaterialNaoEncontradoException;
import io.github.ralfdomingues.structify.dominio.regratecnica.NivelResultadoRegra;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class AnaliseGeometricaServiceTest {

	private final AnaliseGeometricaService analiseGeometricaService = new AnaliseGeometricaService();

	@Test
	void deveAnalisarGeometriaDaParede() {
		ResultadoAnaliseGeometrica resultado = analiseGeometricaService.analisar(
			new BigDecimal("4.00"),
			new BigDecimal("3.00"),
			new BigDecimal("0.09"),
			"BLOCO_CERAMICO"
		);

		assertThat(resultado.area()).isEqualByComparingTo("12.00");
		assertThat(resultado.volume()).isEqualByComparingTo("1.08");
		assertThat(resultado.areaBruta()).isEqualByComparingTo("12.00");
		assertThat(resultado.areaAberturas()).isEqualByComparingTo("0.00");
		assertThat(resultado.areaLiquida()).isEqualByComparingTo("12.00");
		assertThat(resultado.estimativaMaterial().quantidade()).isEqualByComparingTo("336");
		assertThat(resultado.estimativaMaterial().componentes()).hasSize(2);
		assertThat(resultado.estimativaMaterial().componentes().get(1).quantidade()).isEqualByComparingTo("117.6");
		assertThat(resultado.estimativaMaterial().componentes().get(1).unidade()).isEqualTo("L");
		assertThat(resultado.resultadosRegrasTecnicas()).singleElement().satisfies(regra -> {
			assertThat(regra.codigoRegra()).isEqualTo("CARGA_LINEAR_PAREDE_001");
			assertThat(regra.aplicavel()).isFalse();
		});
	}

	@Test
	void deveInformarQuandoCargaLinearNaoCobrirOBlocoControladoDeNoveCentimetros() {
		ResultadoAnaliseGeometrica resultado = analiseGeometricaService.analisar(
			new BigDecimal("4.00"),
			new BigDecimal("2.80"),
			new BigDecimal("0.09"),
			"BLOCO_CERAMICO"
		);

		assertThat(resultado.resultadosRegrasTecnicas()).singleElement().satisfies(regra -> {
			assertThat(regra.aplicavel()).isFalse();
			assertThat(regra.valor()).isNull();
			assertThat(regra.mensagem()).contains("13 cm ou 23 cm");
		});
	}

	@Test
	void deveDescontarAberturasDaAreaLiquidaEDaEstimativa() {
		ResultadoAnaliseGeometrica resultado = analiseGeometricaService.analisar(
			new BigDecimal("4.00"),
			new BigDecimal("3.00"),
			new BigDecimal("0.09"),
			"BLOCO_CERAMICO",
			List.of(
				new Abertura(TipoAbertura.PORTA, new BigDecimal("0.80"), new BigDecimal("2.10"), 1),
				new Abertura(TipoAbertura.JANELA, new BigDecimal("1.20"), new BigDecimal("1.00"), 2)
			)
		);

		assertThat(resultado.areaBruta()).isEqualByComparingTo("12.00");
		assertThat(resultado.areaPortas()).isEqualByComparingTo("1.6800");
		assertThat(resultado.areaJanelas()).isEqualByComparingTo("2.4000");
		assertThat(resultado.areaAberturas()).isEqualByComparingTo("4.0800");
		assertThat(resultado.areaLiquida()).isEqualByComparingTo("7.9200");
		assertThat(resultado.volume()).isEqualByComparingTo("0.712800");
		assertThat(resultado.estimativaMaterial().quantidade()).isEqualByComparingTo("225");
		assertThat(resultado.estimativaMaterial().componentes().get(1).quantidade()).isEqualByComparingTo("77.6");
		assertThat(resultado.memoriaCalculoAberturas()).contains("área líquida = área bruta - área total de aberturas");
	}

	@Test
	void deveLancarExcecaoQuandoMaterialNaoExistir() {
		assertThatThrownBy(() -> analiseGeometricaService.analisar(
			new BigDecimal("4.00"),
			new BigDecimal("3.00"),
			new BigDecimal("0.15"),
			"MATERIAL_INVALIDO"
		))
			.isInstanceOf(MaterialNaoEncontradoException.class)
			.hasMessage("Material não encontrado: MATERIAL_INVALIDO");
	}

	@Test
	void deveLancarExcecaoQuandoAberturaForMaiorQueParede() {
		assertThatThrownBy(() -> analiseGeometricaService.analisar(
			new BigDecimal("2.00"),
			new BigDecimal("2.00"),
			new BigDecimal("0.15"),
			"BLOCO_CERAMICO",
			List.of(new Abertura(TipoAbertura.PORTA, new BigDecimal("3.00"), new BigDecimal("2.00"), 1))
		))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class)
			.hasMessage("A largura de uma abertura não pode ser maior que o comprimento da parede");
	}

	@Test
	void deveAnalisarParedeDeTabuasEMataJuntasComAbertura() {
		ResultadoAnaliseGeometrica resultado = analiseGeometricaService.analisar(
			new BigDecimal("4.00"),
			new BigDecimal("3.00"),
			new BigDecimal("0.10"),
			"TABUA_E_MATA_JUNTA",
			List.of(new Abertura(TipoAbertura.PORTA, new BigDecimal("1.00"), new BigDecimal("2.00"), 1))
		);

		assertThat(resultado.areaLiquida()).isEqualByComparingTo("10.0000");
		assertThat(resultado.estimativaMaterial().quantidade()).isEqualByComparingTo("22.0000");
		assertThat(resultado.estimativaMaterial().componentes()).hasSize(6);
		assertThat(resultado.estimativaMaterial().componentes()).anySatisfy(componente -> {
			assertThat(componente.componente()).isEqualTo("Mata-juntas de 6 cm");
			assertThat(componente.quantidade()).isEqualByComparingTo("34");
			assertThat(componente.memoriaCalculo()).contains("101.20 m lineares / 3.00 m por peça");
		});
		assertThat(resultado.estimativaMaterial().componentes()).anySatisfy(componente -> {
			assertThat(componente.componente()).isEqualTo("Caibros para enquadramento dos vãos");
			assertThat(componente.quantidade()).isEqualByComparingTo("2");
		});
		assertThat(resultado.resultadosRegrasTecnicas().getFirst().codigoRegra()).isEqualTo("ESCOPO_MADEIRA_001");
		assertThat(resultado.resultadosRegrasTecnicas().getFirst().nivel()).isEqualTo(NivelResultadoRegra.ATENCAO);
	}
}
