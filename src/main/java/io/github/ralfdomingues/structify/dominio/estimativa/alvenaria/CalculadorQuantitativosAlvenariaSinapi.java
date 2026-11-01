package io.github.ralfdomingues.structify.dominio.estimativa.alvenaria;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Calcula as quantidades de blocos inteiros e argamassa para a área líquida de alvenaria. */
final class CalculadorQuantitativosAlvenariaSinapi {
  private static final BigDecimal LITROS_POR_METRO_CUBICO = new BigDecimal("1000");

  Resultado calcular(BigDecimal areaAlvenaria, ComposicaoAlvenariaSinapi composicao) {
    BigDecimal blocosCalculados = areaAlvenaria.multiply(composicao.blocosPorMetroQuadrado());
    BigDecimal blocosInteiros = blocosCalculados.setScale(0, RoundingMode.CEILING);
    BigDecimal argamassa =
        areaAlvenaria
            .multiply(composicao.argamassaPorMetroQuadrado())
            .setScale(4, RoundingMode.HALF_UP);
    BigDecimal argamassaLitros = argamassa.multiply(LITROS_POR_METRO_CUBICO).stripTrailingZeros();
    return new Resultado(blocosCalculados, blocosInteiros, argamassa, argamassaLitros);
  }

  record Resultado(
      BigDecimal blocosCalculados,
      BigDecimal blocosInteiros,
      BigDecimal argamassaMetrosCubicos,
      BigDecimal argamassaLitros) {}
}
