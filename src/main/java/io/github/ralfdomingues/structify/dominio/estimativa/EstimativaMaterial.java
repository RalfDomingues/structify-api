package io.github.ralfdomingues.structify.dominio.estimativa;

import java.math.BigDecimal;

public record EstimativaMaterial(
	String codigoMaterial,
	String nomeMaterial,
	BigDecimal quantidade,
	String unidade,
	BigDecimal percentualPerda,
	String memoriaCalculo
) {
}
