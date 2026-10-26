package io.github.ralfdomingues.structify.dominio.pilar;

import java.math.BigDecimal;

public record AcaoCaracteristicaPilar(
	String codigo,
	String descricao,
	BigDecimal valorCaracteristico,
	String natureza
) {
}
