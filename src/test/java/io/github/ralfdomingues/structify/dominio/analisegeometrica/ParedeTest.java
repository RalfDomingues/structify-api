package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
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
}
