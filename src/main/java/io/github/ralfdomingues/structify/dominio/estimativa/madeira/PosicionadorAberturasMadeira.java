package io.github.ralfdomingues.structify.dominio.estimativa.madeira;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Resolve a posição horizontal dos vãos declarados e dos vãos legados sem posição. */
final class PosicionadorAberturasMadeira {
  private PosicionadorAberturasMadeira() {}

  static List<GeometriaMadeira.Vao> posicionar(List<Abertura> aberturas) {
    List<GeometriaMadeira.Vao> vaos = new ArrayList<>();
    BigDecimal inicioLegado = BigDecimal.ZERO;
    for (Abertura abertura : aberturas) {
      for (int indice = 0; indice < abertura.quantidade(); indice++) {
        BigDecimal inicio =
            abertura.possuiPosicaoInformada() ? abertura.inicioHorizontal() : inicioLegado;
        BigDecimal fim = inicio.add(abertura.largura());
        BigDecimal base = abertura.possuiPosicaoInformada() ? abertura.base() : BigDecimal.ZERO;
        vaos.add(new GeometriaMadeira.Vao(inicio, fim, base, base.add(abertura.altura())));
        if (!abertura.possuiPosicaoInformada()) inicioLegado = fim;
      }
    }
    return List.copyOf(vaos);
  }
}
