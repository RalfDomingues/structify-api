package io.github.ralfdomingues.structify.dominio.avaliacao;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao;
import java.util.List;

/** Detecta quando verga ou contraverga atravessa outra abertura posicionada. */
final class VerificadorInterferenciaAberturaElementoVao {
  void avaliar(
      ElementoVao elemento,
      String identificacao,
      List<Abertura> aberturas,
      List<String> impedimentos) {
    for (int indice = 0; indice < aberturas.size(); indice++) {
      Abertura abertura = aberturas.get(indice);
      if (indice + 1 == elemento.indiceAbertura() || !abertura.possuiPosicaoInformada()) continue;
      boolean sobreposicaoHorizontal =
          elemento.inicioHorizontal().compareTo(abertura.fimHorizontal()) < 0
              && elemento.fimHorizontal().compareTo(abertura.inicioHorizontal()) > 0;
      boolean sobreposicaoVertical =
          elemento.base().compareTo(abertura.topo()) < 0
              && elemento.topo().compareTo(abertura.base()) > 0;
      if (sobreposicaoHorizontal && sobreposicaoVertical) {
        impedimentos.add(
            identificacao
                + " atravessa a abertura "
                + (indice + 1)
                + "; afaste os vãos para preservar o elemento local.");
        break;
      }
    }
  }
}
