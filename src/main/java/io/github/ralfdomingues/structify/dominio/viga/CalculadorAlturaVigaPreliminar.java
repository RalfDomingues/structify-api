package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Estima e arredonda a altura preliminar da seção a partir do vão da viga. */
final class CalculadorAlturaVigaPreliminar {
  private static final BigDecimal DIVISOR_VAO = new BigDecimal("10");
  private static final BigDecimal MODULO_ALTURA = new BigDecimal("0.05");

  Resultado calcular(BigDecimal vao) {
    BigDecimal semArredondamento = vao.divide(DIVISOR_VAO, 8, RoundingMode.HALF_UP);
    BigDecimal adotada =
        semArredondamento
            .divide(MODULO_ALTURA, 0, RoundingMode.CEILING)
            .multiply(MODULO_ALTURA)
            .setScale(2, RoundingMode.UNNECESSARY);
    return new Resultado(semArredondamento, adotada);
  }

  record Resultado(BigDecimal semArredondamento, BigDecimal adotada) {}
}
