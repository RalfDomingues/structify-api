package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria;

/** Coordena a reconciliação do fechamento e dos materiais da Casa de Araucária. */
public final class ReconciliadorMateriaisMadeira {
  private final ReconciliadorInventarioVedacaoMadeira reconciliadorInventario =
      new ReconciliadorInventarioVedacaoMadeira();
  private final ConsolidadorMateriaisCasaAraucaria consolidador =
      new ConsolidadorMateriaisCasaAraucaria();

  public ResultadoMateriaisCasaAraucaria reconciliar(
      Parede parede, ResultadoDistribuicaoEstrutural distribuicao, ResultadoCasaAraucaria casa) {
    var estimativa = reconciliadorInventario.reconciliar(parede, casa);
    var consolidacao = consolidador.consolidar(estimativa, distribuicao, casa);
    return new ResultadoMateriaisCasaAraucaria(estimativa, consolidacao);
  }
}
