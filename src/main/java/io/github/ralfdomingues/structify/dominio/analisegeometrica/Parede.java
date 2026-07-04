package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;

public record Parede(BigDecimal comprimento, BigDecimal altura, BigDecimal espessura) {

	public BigDecimal calcularArea() {
		return comprimento.multiply(altura);
	}

	public BigDecimal calcularVolume() {
		return calcularArea().multiply(espessura);
	}
}
