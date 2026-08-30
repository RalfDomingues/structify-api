package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;

public record EntradaViga(
	BigDecimal largura,
	BigDecimal fck,
	BigDecimal cargaLajePorArea,
	BigDecimal areaInfluenciaLaje,
	BigDecimal espessuraLaje,
	String tipoUsoLaje,
	BigDecimal sobrecargaPersonalizadaLaje,
	BigDecimal cargaAdicionalLinear,
	String naturezaCargaAdicional
) {
	public EntradaViga(BigDecimal largura, BigDecimal fck, BigDecimal cargaLajePorArea,
		BigDecimal areaInfluenciaLaje, BigDecimal cargaAdicionalLinear) {
		this(largura, fck, cargaLajePorArea, areaInfluenciaLaje, null, null, null, cargaAdicionalLinear, null);
	}
}
