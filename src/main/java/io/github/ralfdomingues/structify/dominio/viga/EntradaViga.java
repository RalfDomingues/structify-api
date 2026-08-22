package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;

public record EntradaViga(
	BigDecimal vao,
	BigDecimal largura,
	BigDecimal fck,
	BigDecimal cargaLajePorArea,
	BigDecimal areaInfluenciaLaje,
	BigDecimal cargaAdicionalLinear
) {
}
