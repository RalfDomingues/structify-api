package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import java.math.BigDecimal;
import java.util.List;
import io.github.ralfdomingues.structify.dominio.viga.ResultadoViga;
import io.github.ralfdomingues.structify.dominio.pilar.ResultadoPilar;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import io.github.ralfdomingues.structify.dominio.avaliacao.AvaliacaoConfiguracao;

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
	ResultadoPilar resultadoPilar,
	ResultadoDistribuicaoEstrutural distribuicaoEstrutural,
	AvaliacaoConfiguracao avaliacaoConfiguracao,
	List<ElementoVao> elementosVao
) {
	public ResultadoAnaliseGeometrica(
		BigDecimal area, BigDecimal volume, BigDecimal areaBruta, BigDecimal areaPortas,
		BigDecimal areaJanelas, BigDecimal areaAberturas, BigDecimal areaLiquida,
		String memoriaCalculoAberturas, EstimativaMaterial estimativaMaterial,
		List<ResultadoRegraTecnica> resultadosRegrasTecnicas, ResultadoViga resultadoViga
	) {
		this(area, volume, areaBruta, areaPortas, areaJanelas, areaAberturas, areaLiquida,
			memoriaCalculoAberturas, estimativaMaterial, resultadosRegrasTecnicas, resultadoViga, null, null, null, List.of());
	}

	public ResultadoAnaliseGeometrica(
		BigDecimal area, BigDecimal volume, BigDecimal areaBruta, BigDecimal areaPortas,
		BigDecimal areaJanelas, BigDecimal areaAberturas, BigDecimal areaLiquida,
		String memoriaCalculoAberturas, EstimativaMaterial estimativaMaterial,
		List<ResultadoRegraTecnica> resultadosRegrasTecnicas
	) {
		this(area, volume, areaBruta, areaPortas, areaJanelas, areaAberturas, areaLiquida,
			memoriaCalculoAberturas, estimativaMaterial, resultadosRegrasTecnicas, null, null, null, null, List.of());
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
			null,
			null,
			null,
			List.of()
		);
	}
}
