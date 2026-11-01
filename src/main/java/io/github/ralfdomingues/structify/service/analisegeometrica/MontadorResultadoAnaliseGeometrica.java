package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.dominio.avaliacao.AvaliacaoConfiguracao;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import io.github.ralfdomingues.structify.dominio.estimativa.ConsolidacaoMateriais;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import java.util.List;

/** Monta a resposta estável da análise a partir dos resultados das etapas internas. */
final class MontadorResultadoAnaliseGeometrica {
  ResultadoAnaliseGeometrica montar(
      CalculadorGeometriaParede.Resultado geometria,
      EstimativaMaterial estimativaMaterial,
      List<ResultadoRegraTecnica> regras,
      ResultadoDistribuicaoEstrutural distribuicao,
      AvaliacaoConfiguracao avaliacao,
      List<ElementoVao> elementosVao,
      ConsolidacaoMateriais consolidacaoMateriais) {
    return new ResultadoAnaliseGeometrica(
        geometria.areaBruta(),
        geometria.volume(),
        geometria.areaBruta(),
        geometria.areaPortas(),
        geometria.areaJanelas(),
        geometria.areaAberturas(),
        geometria.areaLiquida(),
        geometria.memoriaCalculoAberturas(),
        estimativaMaterial,
        regras,
        distribuicao,
        avaliacao,
        elementosVao,
        consolidacaoMateriais);
  }
}
