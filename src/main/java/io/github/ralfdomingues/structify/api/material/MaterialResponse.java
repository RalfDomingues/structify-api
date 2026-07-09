package io.github.ralfdomingues.structify.api.material;

import java.math.BigDecimal;

public record MaterialResponse(
	String codigo,
	String nome,
	String unidadeEstimativa,
	BigDecimal percentualPerda
) {
}
