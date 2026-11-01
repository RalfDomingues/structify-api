package io.github.ralfdomingues.structify.dominio.avaliacao;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoElementoVao;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import java.util.List;

/** Verifica encaixe e sobreposição geométrica de vergas e contravergas. */
final class VerificadorConflitosElementosVao {
  private final VerificadorSobreposicaoElementosVao verificadorSobreposicao =
      new VerificadorSobreposicaoElementosVao();
  private final VerificadorApoiosJuntasElementoVao verificadorApoiosJuntas =
      new VerificadorApoiosJuntasElementoVao();
  private final VerificadorInterferenciaAberturaElementoVao verificadorAberturas =
      new VerificadorInterferenciaAberturaElementoVao();

  void avaliar(
      List<ElementoVao> elementosVao,
      List<Abertura> aberturas,
      ResultadoDistribuicaoEstrutural distribuicao,
      List<String> impedimentos,
      List<String> ressalvas,
      List<String> atendidos) {
    avaliarElementosVao(aberturas, elementosVao, distribuicao, impedimentos, ressalvas, atendidos);
    verificadorSobreposicao.avaliar(elementosVao, ressalvas);
  }

  private void avaliarElementosVao(
      List<Abertura> aberturas,
      List<ElementoVao> elementosVao,
      ResultadoDistribuicaoEstrutural distribuicao,
      List<String> impedimentos,
      List<String> ressalvas,
      List<String> atendidos) {
    for (ElementoVao elemento : elementosVao) {
      String identificacao = identificacao(elemento);
      if (!elemento.aplicavel()) {
        ressalvas.add(
            identificacao
                + " está fora da faixa controlada de vão até 1,50 m e exige definição específica.");
        continue;
      }
      if (!elemento.cabeNaParede())
        impedimentos.add(
            identificacao
                + " não cabe na parede com o traspasse adotado; afaste a abertura da borda ou aumente a parede.");
      verificadorApoiosJuntas.avaliar(
          elemento, identificacao, distribuicao, impedimentos, atendidos);
      verificadorAberturas.avaliar(elemento, identificacao, aberturas, impedimentos);
    }
  }

  private String identificacao(ElementoVao elemento) {
    return (elemento.tipoElemento() == TipoElementoVao.VERGA ? "Verga" : "Contraverga")
        + " da abertura "
        + elemento.indiceAbertura();
  }
}
