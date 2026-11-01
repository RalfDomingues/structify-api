package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.avaliacao.AvaliacaoConfiguracao;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import io.github.ralfdomingues.structify.dominio.estimativa.ConsolidacaoMateriais;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import java.math.BigDecimal;
import java.util.List;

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
    ResultadoDistribuicaoEstrutural distribuicaoEstrutural,
    AvaliacaoConfiguracao avaliacaoConfiguracao,
    List<ElementoVao> elementosVao,
    ConsolidacaoMateriais consolidacaoMateriais) {
  public ResultadoAnaliseGeometrica(
      BigDecimal area,
      BigDecimal volume,
      BigDecimal areaBruta,
      BigDecimal areaPortas,
      BigDecimal areaJanelas,
      BigDecimal areaAberturas,
      BigDecimal areaLiquida,
      String memoriaCalculoAberturas,
      EstimativaMaterial estimativaMaterial,
      List<ResultadoRegraTecnica> resultadosRegrasTecnicas) {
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
        resultadosRegrasTecnicas,
        null,
        null,
        List.of(),
        null);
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
      EstimativaMaterial estimativaMaterial) {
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
        List.of(),
        null);
  }
}
