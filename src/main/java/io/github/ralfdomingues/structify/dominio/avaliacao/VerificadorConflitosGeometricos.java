package io.github.ralfdomingues.structify.dominio.avaliacao;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import java.util.List;

/** Coordena a avaliação de conflitos entre aberturas e elementos estruturais locais. */
final class VerificadorConflitosGeometricos {
  private final VerificadorConflitosAberturas verificadorAberturas =
      new VerificadorConflitosAberturas();
  private final VerificadorConflitosElementosVao verificadorElementos =
      new VerificadorConflitosElementosVao();

  void avaliar(
      List<Abertura> aberturas,
      List<ElementoVao> elementosVao,
      ResultadoDistribuicaoEstrutural distribuicao,
      List<String> impedimentos,
      List<String> ressalvas,
      List<String> atendidos) {
    verificadorAberturas.avaliar(aberturas, distribuicao, impedimentos);
    verificadorElementos.avaliar(
        elementosVao, aberturas, distribuicao, impedimentos, ressalvas, atendidos);
  }
}
