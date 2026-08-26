package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import java.math.BigDecimal;
import java.util.List;
import io.github.ralfdomingues.structify.dominio.viga.ResultadoViga;
import io.github.ralfdomingues.structify.dominio.pilar.ResultadoPilar;

public record ResultadoAnaliseGeometrica(
	BigDecimal area,
	BigDecimal volume,
	BigDecimal areaBruta,
	BigDecimal areaPortas,
	BigDecimal areaJanelas,
	BigDecimal areaAberturas,
	BigDecimal areaLiquida,
	String memoriaCalculoAberturas,
	EstimativaMaterial estimativaMaterial,
	List<ResultadoRegraTecnica> resultadosRegrasTecnicas,
	ResultadoViga resultadoViga,
	ResultadoPilar resultadoPilar
) {
	public ResultadoAnaliseGeometrica(
		BigDecimal area, BigDecimal volume, BigDecimal areaBruta, BigDecimal areaPortas,
		BigDecimal areaJanelas, BigDecimal areaAberturas, BigDecimal areaLiquida,
		String memoriaCalculoAberturas, EstimativaMaterial estimativaMaterial,
		List<ResultadoRegraTecnica> resultadosRegrasTecnicas, ResultadoViga resultadoViga
	) {
		this(area, volume, areaBruta, areaPortas, areaJanelas, areaAberturas, areaLiquida,
			memoriaCalculoAberturas, estimativaMaterial, resultadosRegrasTecnicas, resultadoViga, null);
	}

	public ResultadoAnaliseGeometrica(
		BigDecimal area, BigDecimal volume, BigDecimal areaBruta, BigDecimal areaPortas,
		BigDecimal areaJanelas, BigDecimal areaAberturas, BigDecimal areaLiquida,
		String memoriaCalculoAberturas, EstimativaMaterial estimativaMaterial,
		List<ResultadoRegraTecnica> resultadosRegrasTecnicas
	) {
		this(area, volume, areaBruta, areaPortas, areaJanelas, areaAberturas, areaLiquida,
			memoriaCalculoAberturas, estimativaMaterial, resultadosRegrasTecnicas, null, null);
	}

	public ResultadoAnaliseGeometrica(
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
		this(
			area,
			volume,
			areaBruta,
			areaPortas,
			areaJanelas,
			areaAberturas,
			areaLiquida,
			memoriaCalculoAberturas,
			estimativaMaterial,
			List.of(),
			null,
			null
		);
	}
}
