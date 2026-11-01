package io.github.ralfdomingues.structify.service.analisegeometrica;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Constrói os limites longitudinais a partir da quantidade e dos apoios adotados. */
final class MontadorLimitesPaineisEstruturais {
  CalculadorLimitesPaineisEstruturais.Resultado montar(
      BigDecimal comprimento, int quantidade, List<BigDecimal> apoios) {
    BigDecimal comprimentoPainel =
        comprimento.divide(BigDecimal.valueOf(quantidade), 8, RoundingMode.HALF_UP);
    List<BigDecimal> limites = new ArrayList<>();
    limites.add(BigDecimal.ZERO);
    if (!apoios.isEmpty()) limites.addAll(apoios);
    else
      for (int indice = 1; indice < quantidade; indice++)
        limites.add(comprimentoPainel.multiply(BigDecimal.valueOf(indice)));
    limites.add(comprimento);
    return new CalculadorLimitesPaineisEstruturais.Resultado(
        quantidade, List.copyOf(limites), apoios);
  }
}
