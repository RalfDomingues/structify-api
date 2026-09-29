package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CalculadoraResistenciaVergaTest {
	private final CalculadoraResistenciaVerga calculadora = new CalculadoraResistenciaVerga();

	@Test
	void deveCalcularCargaESeuLimiteComPerfilFixoIndependenteDaSolicitacao() {
		var baixa = calculadora.calcular(new BigDecimal("1.00"), new BigDecimal("0.10"),
			new BigDecimal("0.10"), new BigDecimal("1.00"));
		var alta = calculadora.calcular(new BigDecimal("1.00"), new BigDecimal("0.10"),
			new BigDecimal("0.10"), new BigDecimal("5.00"));

		// Peso próprio no vão = 0,25 kN; solicitação = 1,35 × 0,25 + 1,50 × 1,00.
		assertThat(baixa.cargaSolicitanteKN()).isEqualByComparingTo("1.83750");
		assertThat(baixa.limiteResistenteKN()).isCloseTo(new BigDecimal("14.24467430"),
			org.assertj.core.data.Offset.offset(new BigDecimal("0.00000002")));
		assertThat(alta.limiteResistenteKN()).isEqualByComparingTo(baixa.limiteResistenteKN());
		assertThat(alta.cargaSolicitanteKN()).isGreaterThan(baixa.cargaSolicitanteKN());
		assertThat(baixa.capacidadeSuficiente()).isTrue();
	}

	@Test
	void deveReprovarQuandoCargaDaAlvenariaUltrapassaOLimite() {
		var resultado = calculadora.calcular(new BigDecimal("1"), new BigDecimal("0.10"),
			new BigDecimal("0.10"), new BigDecimal("10"));
		assertThat(resultado.capacidadeSuficiente()).isFalse();
	}

	@Test
	void deveInformarDadosInsuficientesQuandoPerfilNaoCouberNaAltura() {
		var resultado = calculadora.calcular(new BigDecimal("1"), new BigDecimal("0.10"),
			new BigDecimal("0.02"), BigDecimal.ZERO);
		assertThat(resultado.estado()).isEqualTo("DADOS_INSUFICIENTES");
		assertThat(resultado.limiteResistenteKN()).isNull();
	}

	@Test
	void deveRejeitarVaoGeometriaOuCargaInvalida() {
		assertThatThrownBy(() -> calculadora.calcular(BigDecimal.ZERO, new BigDecimal("0.10"),
			new BigDecimal("0.10"), BigDecimal.ZERO)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> calculadora.calcular(new BigDecimal("1"), new BigDecimal("0.10"),
			new BigDecimal("0.10"), new BigDecimal("-1"))).isInstanceOf(IllegalArgumentException.class);
	}
}
