package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.dominio.avaliacao.AvaliadorCasaAraucaria;
import io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.regratecnica.RegraAcaoLinearVedacaoCasaAraucaria;
import io.github.ralfdomingues.structify.dominio.regratecnica.RegraResistenciaParede;
import java.math.BigDecimal;
import java.util.List;

/** Combina os resultados específicos da Casa de Araucária com a análise da parede. */
final class ReconciliadorAnaliseCasaAraucaria {
  private final ReconciliadorMateriaisMadeira reconciliadorMateriaisMadeira =
      new ReconciliadorMateriaisMadeira();
  private final RegraAcaoLinearVedacaoCasaAraucaria regraAcaoLinear =
      new RegraAcaoLinearVedacaoCasaAraucaria();
  private final AvaliadorCasaAraucaria avaliadorCasaAraucaria = new AvaliadorCasaAraucaria();
  private final RegraResistenciaParede regraResistenciaParede = new RegraResistenciaParede();

  ResultadoAnaliseGeometrica reconciliar(
      ResultadoAnaliseGeometrica base,
      BigDecimal comprimento,
      BigDecimal altura,
      BigDecimal espessura,
      ResultadoCasaAraucaria casa) {
    Parede parede = new Parede(comprimento, altura, espessura);
    ResultadoMateriaisCasaAraucaria materiais =
        reconciliadorMateriaisMadeira.reconciliar(parede, base.distribuicaoEstrutural(), casa);
    var regra = regraAcaoLinear.avaliar(parede, base.resultadosRegrasTecnicas().getFirst(), casa);
    var avaliacao = avaliadorCasaAraucaria.avaliar(comprimento, materiais.estimativa(), casa);
    var resistencia =
        regraResistenciaParede.avaliar(parede, Material.TABUA_E_MATA_JUNTA, regra.valor());
    return new ResultadoAnaliseGeometrica(
        base.area(),
        base.volume(),
        base.areaBruta(),
        base.areaPortas(),
        base.areaJanelas(),
        base.areaAberturas(),
        base.areaLiquida(),
        base.memoriaCalculoAberturas(),
        materiais.estimativa(),
        List.of(regra, resistencia),
        base.distribuicaoEstrutural(),
        avaliacao,
        base.elementosVao(),
        materiais.consolidacao());
  }
}
