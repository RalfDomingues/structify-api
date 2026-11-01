package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import java.math.BigDecimal;

/** Resolve a dimensão longitudinal adotada, incluindo o padrão do modelo atual. */
final class DimensaoPilarAdotada {
  private static final BigDecimal DIMENSAO_PADRAO = new BigDecimal("0.19");

  private DimensaoPilarAdotada() {}

  static BigDecimal obter(EntradaPilar entradaPilar) {
    return entradaPilar.menorDimensao() == null ? DIMENSAO_PADRAO : entradaPilar.menorDimensao();
  }
}
