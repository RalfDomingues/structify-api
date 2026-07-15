package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class AberturaTest {

	@Test
	void deveCalcularAreaTotalPelaGeometriaEQuantidade() {
		Abertura abertura = new Abertura(
			TipoAbertura.PORTA,
			new BigDecimal("0.80"),
			new BigDecimal("2.10"),
			3
		);

		assertThat(abertura.calcularAreaTotal()).isEqualByComparingTo("5.0400");
	}

	@Test
	void deveManterProporcionalidadeComAQuantidade() {
		Abertura umaJanela = new Abertura(
			TipoAbertura.JANELA,
			new BigDecimal("1.20"),
			new BigDecimal("1.00"),
			1
		);
		Abertura duasJanelas = new Abertura(
			TipoAbertura.JANELA,
			new BigDecimal("1.20"),
			new BigDecimal("1.00"),
			2
		);

		assertThat(duasJanelas.calcularAreaTotal())
			.isEqualByComparingTo(umaJanela.calcularAreaTotal().multiply(new BigDecimal("2")));
	}
}
