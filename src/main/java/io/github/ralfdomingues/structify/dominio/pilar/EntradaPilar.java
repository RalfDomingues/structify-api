package io.github.ralfdomingues.structify.dominio.pilar;

import java.math.BigDecimal;

public record EntradaPilar(
	BigDecimal alturaLivre,
	String posicao,
	BigDecimal menorDimensao
) {
}
