package io.github.ralfdomingues.structify.service.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class AnaliseGeometricaServiceTest {

	private final AnaliseGeometricaService analiseGeometricaService = new AnaliseGeometricaService();

	@Test
	void deveAnalisarGeometriaDaParede() {
		ResultadoAnaliseGeometrica resultado = analiseGeometricaService.analisar(
			new BigDecimal("4.00"),
			new BigDecimal("3.00"),
			new BigDecimal("0.15")
		);

		assertThat(resultado.area()).isEqualByComparingTo("12.00");
		assertThat(resultado.volume()).isEqualByComparingTo("1.80");
	}
}
