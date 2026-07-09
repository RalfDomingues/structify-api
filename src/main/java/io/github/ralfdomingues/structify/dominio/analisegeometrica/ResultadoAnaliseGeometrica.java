package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import java.math.BigDecimal;

public record ResultadoAnaliseGeometrica(
	BigDecimal area,
	BigDecimal volume,
	BigDecimal areaBruta,
	BigDecimal areaPortas,
	BigDecimal areaJanelas,
	BigDecimal areaAberturas,
	BigDecimal areaLiquida,
	String memoriaCalculoAberturas,
	EstimativaMaterial estimativaMaterial
) {
}
