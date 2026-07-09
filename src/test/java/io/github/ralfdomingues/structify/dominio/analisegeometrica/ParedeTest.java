package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class ParedeTest {

	@Test
	void deveCalcularAreaDaParede() {
		Parede parede = new Parede(
			new BigDecimal("4.00"),
			new BigDecimal("3.00"),
			new BigDecimal("0.15")
		);

		BigDecimal area = parede.calcularArea();

		assertThat(area).isEqualByComparingTo("12.00");
	}

	@Test
	void deveCalcularVolumeDaParede() {
		Parede parede = new Parede(
			new BigDecimal("4.00"),
			new BigDecimal("3.00"),
			new BigDecimal("0.15")
		);

		BigDecimal volume = parede.calcularVolume();

		assertThat(volume).isEqualByComparingTo("1.80");
	}

	@Test
	void deveCalcularAreaTotalDePortasEJanelas() {
		Parede parede = new Parede(
			new BigDecimal("4.00"),
			new BigDecimal("3.00"),
			new BigDecimal("0.15")
		);
		List<Abertura> aberturas = List.of(
			new Abertura(TipoAbertura.PORTA, new BigDecimal("0.80"), new BigDecimal("2.10"), 1),
			new Abertura(TipoAbertura.JANELA, new BigDecimal("1.20"), new BigDecimal("1.00"), 2)
		);

		assertThat(parede.calcularAreaPortas(aberturas)).isEqualByComparingTo("1.6800");
		assertThat(parede.calcularAreaJanelas(aberturas)).isEqualByComparingTo("2.4000");
		assertThat(parede.calcularAreaAberturas(aberturas)).isEqualByComparingTo("4.0800");
	}

	@Test
	void deveCalcularAreaLiquidaEVolumeLiquido() {
		Parede parede = new Parede(
			new BigDecimal("4.00"),
			new BigDecimal("3.00"),
			new BigDecimal("0.15")
		);
		List<Abertura> aberturas = List.of(
			new Abertura(TipoAbertura.PORTA, new BigDecimal("0.80"), new BigDecimal("2.10"), 1),
			new Abertura(TipoAbertura.JANELA, new BigDecimal("1.20"), new BigDecimal("1.00"), 2)
		);

		assertThat(parede.calcularAreaLiquida(aberturas)).isEqualByComparingTo("7.9200");
		assertThat(parede.calcularVolumeLiquido(aberturas)).isEqualByComparingTo("1.188000");
	}
}
