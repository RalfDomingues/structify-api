package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import io.github.ralfdomingues.structify.dominio.estimativa.ConsolidacaoMateriais;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.TotalMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.consolidacao.ConsolidadorMateriais;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.NomesComponentesMadeira;
import io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria;
import java.util.ArrayList;
import java.util.List;

/** Consolida materiais estruturais em unidades e preserva os volumes sem composição. */
final class ConsolidadorMateriaisCasaAraucaria {
  private static final String MEMORIA =
      "Peças de madeira consolidadas em unidades inteiras; dimensões e volumes permanecem na memória. Sem plano otimizado de cortes ou verificação resistente.";
  private final ConsolidadorMateriais consolidador = new ConsolidadorMateriais();
  private final MontadorTotaisUnidadesMadeira montadorTotaisUnidades =
      new MontadorTotaisUnidadesMadeira();

  ConsolidacaoMateriais consolidar(
      EstimativaMaterial estimativa,
      ResultadoDistribuicaoEstrutural distribuicao,
      ResultadoCasaAraucaria casa) {
    var base = consolidador.consolidar(estimativa, List.of(), distribuicao, null);
    List<TotalMaterial> totais =
        new ArrayList<>(
            base.totais().stream()
                .filter(
                    total ->
                        !total.material().equals(NomesComponentesMadeira.TABUAS_FECHAMENTO)
                            && !total
                                .material()
                                .equals(NomesComponentesMadeira.MATA_JUNTAS_DUAS_FACES))
                .toList());
    totais.addAll(montadorTotaisUnidades.montar(casa));
    return new ConsolidacaoMateriais(List.copyOf(totais), base.volumesSemComposicao(), MEMORIA);
  }
}
