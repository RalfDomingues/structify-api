package io.github.ralfdomingues.structify.dominio.regratecnica;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RegraCargaLinearParedeTest {

	private final RegraCargaLinearParede regra = new RegraCargaLinearParede();

	@Test
	void deveReproduzirExemploNumericoDaFonteParaTijoloFurado() {
		Parede parede = new Parede(
			new BigDecimal("4.00"),
			new BigDecimal("2.80"),
			new BigDecimal("0.13")
		);

		ResultadoRegraTecnica resultado = regra.avaliar(parede, Material.BLOCO_CERAMICO);

		assertThat(resultado.aplicavel()).isTrue();
		assertThat(resultado.nivel()).isEqualTo(NivelResultadoRegra.INFORMACAO);
		assertThat(resultado.valor()).isEqualByComparingTo("616.00");
		assertThat(resultado.unidade()).isEqualTo("kgf/m");
		assertThat(resultado.fonte()).contains("p. 31", "Tabela 8");
		assertThat(resultado.versao()).isEqualTo("1.0.0");
		assertThat(resultado.interpretacao()).contains("ação permanente linear", "não é", "dimensionamento");
		assertThat(resultado.motivoAplicabilidade()).contains("coeficiente explícito");
		assertThat(resultado.referenciaAtualRelacionada()).contains("NBR 6120:2019", "NBR 6118:2023", "não substituem");
	}

	@Test
	void deveCalcularCargaDeBlocoDeConcretoComValorDaTabela() {
		Parede parede = new Parede(
			new BigDecimal("5.00"),
			new BigDecimal("3.00"),
			new BigDecimal("0.23")
		);

		ResultadoRegraTecnica resultado = regra.avaliar(parede, Material.BLOCO_CONCRETO);

		assertThat(resultado.valor()).isEqualByComparingTo("1050.00");
	}

	@Test
	void deveManterCargaLinearProporcionalAAltura() {
		ResultadoRegraTecnica resultadoDoisMetros = regra.avaliar(
			new Parede(new BigDecimal("4"), new BigDecimal("2"), new BigDecimal("0.13")),
			Material.BLOCO_CERAMICO
		);
		ResultadoRegraTecnica resultadoQuatroMetros = regra.avaliar(
			new Parede(new BigDecimal("4"), new BigDecimal("4"), new BigDecimal("0.13")),
			Material.BLOCO_CERAMICO
		);

		assertThat(resultadoQuatroMetros.valor())
			.isEqualByComparingTo(resultadoDoisMetros.valor().multiply(new BigDecimal("2")));
	}

	@Test
	void deveGerarAlertaSemExtrapolarEspessuraNaoCoberta() {
		Parede parede = new Parede(
			new BigDecimal("4.00"),
			new BigDecimal("2.80"),
			new BigDecimal("0.15")
		);

		ResultadoRegraTecnica resultado = regra.avaliar(parede, Material.BLOCO_CERAMICO);

		assertThat(resultado.aplicavel()).isFalse();
		assertThat(resultado.nivel()).isEqualTo(NivelResultadoRegra.ALERTA);
		assertThat(resultado.valor()).isNull();
		assertThat(resultado.mensagem()).contains("13 cm", "23 cm");
		assertThat(resultado.interpretacao()).contains("não consta", "tabela histórica");
		assertThat(resultado.motivoAplicabilidade()).contains("não corresponde exatamente");
	}

	@Test
	void deveAceitarEspessuraEquivalenteComEscalaDiferente() {
		Parede parede = new Parede(
			new BigDecimal("4.00"),
			new BigDecimal("3.00"),
			new BigDecimal("0.1300")
		);

		assertThat(regra.avaliar(parede, Material.BLOCO_CERAMICO).aplicavel()).isTrue();
	}

	@ParameterizedTest
	@ValueSource(strings = {"0.1299", "0.1301", "0.2299", "0.2301"})
	void deveRejeitarValoresImediatamenteForaDasEspessurasPublicadas(String espessura) {
		Parede parede = new Parede(
			new BigDecimal("4.00"),
			new BigDecimal("3.00"),
			new BigDecimal(espessura)
		);

		ResultadoRegraTecnica resultado = regra.avaliar(parede, Material.BLOCO_CERAMICO);

		assertThat(resultado.aplicavel()).isFalse();
		assertThat(resultado.nivel()).isEqualTo(NivelResultadoRegra.ALERTA);
	}
}
