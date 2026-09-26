package io.github.ralfdomingues.structify.dominio.madeira;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CalculadoraResistenciaFlexaoMadeiraTest {
	private final CalculadoraResistenciaFlexaoMadeira calculadora = new CalculadoraResistenciaFlexaoMadeira();

	@Test
	void deveReproduzirOraculoIndependenteDaSecaoRetangularC14() {
		var resultado = calculadora.calcular(new BigDecimal("0.06"), new BigDecimal("0.16"),
			new BigDecimal("2.5035936"), BigDecimal.ZERO);

		// W = 0,06 × 0,16² / 6 = 0,000256 m³.
		// fm,d = 14 × 0,70 × 0,70 / 1,4 = 4,9 MPa; MRd = 4,9 × 0,000256 × 1000.
		assertThat(resultado.moduloResistenteM3()).isEqualByComparingTo("0.0002560000");
		assertThat(resultado.resistenciaCalculoMPa()).isEqualByComparingTo("4.9000000000");
		assertThat(resultado.momentoSolicitanteKNm()).isEqualByComparingTo("3.2546716800");
		assertThat(resultado.momentoResistenteKNm()).isEqualByComparingTo("1.2544000000");
		assertThat(resultado.secaoAtende()).isFalse();
		assertThat(resultado.limitacoes()).contains("nao observado");
	}

	@Test
	void deveAumentarResistenciaComAlturaMantendoPerfilEBase() {
		var baixa = calculadora.calcular(new BigDecimal("0.06"), new BigDecimal("0.16"),
			BigDecimal.ZERO, BigDecimal.ZERO);
		var alta = calculadora.calcular(new BigDecimal("0.06"), new BigDecimal("0.32"),
			BigDecimal.ZERO, BigDecimal.ZERO);

		assertThat(alta.momentoResistenteKNm()).isEqualByComparingTo(
			baixa.momentoResistenteKNm().multiply(new BigDecimal("4")));
	}
}
