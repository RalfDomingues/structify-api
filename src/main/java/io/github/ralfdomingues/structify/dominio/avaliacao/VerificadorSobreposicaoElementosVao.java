package io.github.ralfdomingues.structify.dominio.avaliacao;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao;
import java.util.List;

/** Identifica zonas de verga e contraverga que se sobrepõem entre aberturas diferentes. */
final class VerificadorSobreposicaoElementosVao {
  void avaliar(List<ElementoVao> elementosVao, List<String> ressalvas) {
    for (int primeiro = 0; primeiro < elementosVao.size(); primeiro++) {
      ElementoVao a = elementosVao.get(primeiro);
      if (!a.aplicavel()) continue;
      for (int segundo = primeiro + 1; segundo < elementosVao.size(); segundo++) {
        ElementoVao b = elementosVao.get(segundo);
        if (!b.aplicavel() || a.indiceAbertura() == b.indiceAbertura()) continue;
        boolean sobreposicaoHorizontal =
            a.inicioHorizontal().compareTo(b.fimHorizontal()) < 0
                && a.fimHorizontal().compareTo(b.inicioHorizontal()) > 0;
        boolean sobreposicaoVertical =
            a.base().compareTo(b.topo()) < 0 && a.topo().compareTo(b.base()) > 0;
        if (sobreposicaoHorizontal && sobreposicaoVertical)
          ressalvas.add(
              "As zonas de "
                  + a.tipoElemento().name().toLowerCase()
                  + " da abertura "
                  + a.indiceAbertura()
                  + " e "
                  + b.tipoElemento().name().toLowerCase()
                  + " da abertura "
                  + b.indiceAbertura()
                  + " se sobrepõem; afaste os vãos ou detalhe uma solução conjunta.");
      }
    }
  }
}
