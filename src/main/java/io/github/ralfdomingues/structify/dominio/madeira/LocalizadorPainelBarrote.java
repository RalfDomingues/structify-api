package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.util.List;

/** Localiza o painel da parede que contém a posição longitudinal de um barrote. */
final class LocalizadorPainelBarrote {
  int localizar(BigDecimal x, List<BigDecimal> eixos) {
    for (int indice = 1; indice < eixos.size(); indice++) {
      if (x.compareTo(eixos.get(indice)) < 0 || indice == eixos.size() - 1) return indice - 1;
    }
    throw new IllegalArgumentException("Barrote fora dos painéis");
  }
}
