package io.github.ralfdomingues.structify.dominio.avaliacao;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import java.math.BigDecimal;
import java.util.List;

/** Verifica interferência das aberturas posicionadas com juntas e pilares. */
final class VerificadorConflitosAberturas {
  void avaliar(
      List<Abertura> aberturas,
      ResultadoDistribuicaoEstrutural distribuicao,
      List<String> impedimentos) {
    for (int indice = 0; indice < aberturas.size(); indice++) {
      Abertura abertura = aberturas.get(indice);
      String identificacao =
          (abertura.tipo() == TipoAbertura.PORTA ? "Porta " : "Janela ") + (indice + 1);
      if (!abertura.possuiPosicaoInformada()) continue;
      var juntasConflitantes =
          distribuicao.paineis().stream()
              .map(painel -> painel.fim())
              .filter(
                  posicao ->
                      posicao.compareTo(abertura.inicioHorizontal()) > 0
                          && posicao.compareTo(abertura.fimHorizontal()) < 0)
              .toList();
      if (!juntasConflitantes.isEmpty())
        impedimentos.add(
            identificacao
                + " atravessa uma junta de painéis e precisa ser movida."
                + " Posição atual: entre "
                + abertura.inicioHorizontal()
                + " m e "
                + abertura.fimHorizontal()
                + " m.");
      var pilaresConflitantes =
          distribuicao.pilares().stream()
              .filter(
                  pilar ->
                      sobrepoeHorizontalmente(
                          abertura.inicioHorizontal(),
                          abertura.fimHorizontal(),
                          pilar.inicioHorizontal(),
                          pilar.fimHorizontal()))
              .toList();
      if (!pilaresConflitantes.isEmpty())
        impedimentos.add(
            identificacao
                + " atravessa a seção física de um pilar e precisa ser movida."
                + " Faixa ocupada pelo pilar: de "
                + pilaresConflitantes.getFirst().inicioHorizontal()
                + " m a "
                + pilaresConflitantes.getFirst().fimHorizontal()
                + " m.");
    }
  }

  private boolean sobrepoeHorizontalmente(
      BigDecimal inicioA, BigDecimal fimA, BigDecimal inicioB, BigDecimal fimB) {
    return inicioA.compareTo(fimB) < 0 && fimA.compareTo(inicioB) > 0;
  }
}
