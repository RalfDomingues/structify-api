package io.github.ralfdomingues.structify.dominio.pilar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CalculadoraResistenciaCompressaoConcretoTest {
	private final CalculadoraResistenciaCompressaoConcreto calculadora =
		new CalculadoraResistenciaCompressaoConcreto();

	@Test
	void deveManterOLimiteDaSecaoIndependenteDaCargaAplicada() {
		var baixa = calculadora.calcular(new BigDecimal("40"), new BigDecimal("0.0361"), new BigDecimal("25"));
		var alta = calculadora.calcular(new BigDecimal("400"), new BigDecimal("0.0361"), new BigDecimal("25"));

		assertThat(baixa.limiteResistenteKN()).isEqualByComparingTo(alta.limiteResistenteKN());
		assertThat(baixa.capacidadeSuficiente()).isTrue();
		assertThat(alta.cargaSolicitanteKN()).isEqualByComparingTo("400");
		assertThat(baixa.perfil()).isEqualTo("PERFIL_INTERNO_CONCRETO_CA50_2%");
		assertThat(baixa.limiteResistenteKN()).isCloseTo(new BigDecimal("850.90054348"),
			org.assertj.core.data.Offset.offset(new BigDecimal("0.00000002")));
	}

	@Test
	void deveReprovarQuandoCargaUltrapassaOLimite() {
		var resultado = calculadora.calcular(new BigDecimal("900"), new BigDecimal("0.0361"), new BigDecimal("25"));
		assertThat(resultado.capacidadeSuficiente()).isFalse();
	}

	@Test
	void deveRecusarClasseForaDoPerfilControlado() {
		var resultado = calculadora.calcular(new BigDecimal("40"), new BigDecimal("0.0361"), new BigDecimal("32"));
		assertThat(resultado.estado()).isEqualTo("DADOS_INSUFICIENTES");
		assertThat(resultado.limiteResistenteKN()).isNull();
	}

	@Test
	void deveRejeitarSolicitacaoOuGeometriaInvalida() {
		assertThatThrownBy(() -> calculadora.calcular(new BigDecimal("-1"), new BigDecimal("0.0361"), new BigDecimal("25")))
			.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> calculadora.calcular(BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("25")))
			.isInstanceOf(IllegalArgumentException.class);
	}
}
