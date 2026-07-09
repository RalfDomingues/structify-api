package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;

public record Abertura(TipoAbertura tipo, BigDecimal largura, BigDecimal altura, Integer quantidade) {

	public BigDecimal calcularAreaTotal() {
		return largura.multiply(altura).multiply(BigDecimal.valueOf(quantidade));
	}
}
