package io.github.ralfdomingues.structify.api.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import java.math.BigDecimal;
import java.util.List;

public record AnaliseGeometricaResponse(
	BigDecimal area,
	BigDecimal volume,
	BigDecimal areaBruta,
	BigDecimal areaPortas,
	BigDecimal areaJanelas,
	BigDecimal areaAberturas,
	BigDecimal areaLiquida,
	String memoriaCalculoAberturas,
	EstimativaMaterial estimativaMaterial,
	List<ResultadoRegraTecnica> resultadosRegrasTecnicas
) {
}
