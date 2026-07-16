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
			new BigDecimal("0.15"),
			"BLOCO_CERAMICO"
		);

		assertThat(resultado.area()).isEqualByComparingTo("12.00");
		assertThat(resultado.volume()).isEqualByComparingTo("1.80");
		assertThat(resultado.areaBruta()).isEqualByComparingTo("12.00");
		assertThat(resultado.areaAberturas()).isEqualByComparingTo("0.00");
		assertThat(resultado.areaLiquida()).isEqualByComparingTo("12.00");
		assertThat(resultado.estimativaMaterial().quantidade()).isEqualByComparingTo("1.9800");
		assertThat(resultado.resultadosRegrasTecnicas()).singleElement().satisfies(regra -> {
			assertThat(regra.codigoRegra()).isEqualTo("CARGA_LINEAR_PAREDE_001");
			assertThat(regra.aplicavel()).isFalse();
		});
	}

	@Test
	void deveIncluirCargaLinearPreliminarQuandoConfiguracaoForCoberta() {
		ResultadoAnaliseGeometrica resultado = analiseGeometricaService.analisar(
			new BigDecimal("4.00"),
			new BigDecimal("2.80"),
			new BigDecimal("0.13"),
			"BLOCO_CERAMICO"
		);

		assertThat(resultado.resultadosRegrasTecnicas()).singleElement().satisfies(regra -> {
			assertThat(regra.aplicavel()).isTrue();
			assertThat(regra.valor()).isEqualByComparingTo("616.00");
			assertThat(regra.memoriaCalculo()).contains("220", "2.80");
		});
	}

	@Test
	void deveDescontarAberturasDaAreaLiquidaEDaEstimativa() {
		ResultadoAnaliseGeometrica resultado = analiseGeometricaService.analisar(
			new BigDecimal("4.00"),
			new BigDecimal("3.00"),
			new BigDecimal("0.15"),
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
		assertThat(resultado.volume()).isEqualByComparingTo("1.188000");
		assertThat(resultado.estimativaMaterial().quantidade()).isEqualByComparingTo("1.3068");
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
		assertThat(resultado.estimativaMaterial().quantidade()).isEqualByComparingTo("11.0000");
		assertThat(resultado.estimativaMaterial().componentes()).hasSize(4);
		assertThat(resultado.resultadosRegrasTecnicas().getFirst().codigoRegra()).isEqualTo("ESCOPO_MADEIRA_001");
		assertThat(resultado.resultadosRegrasTecnicas().getFirst().nivel()).isEqualTo(NivelResultadoRegra.ATENCAO);
	}
}
