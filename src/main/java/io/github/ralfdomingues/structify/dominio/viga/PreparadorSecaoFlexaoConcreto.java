package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Converte a seção para unidades de projeto e prepara as resistências e a armadura mínima. */
final class PreparadorSecaoFlexaoConcreto {
  private static final BigDecimal GAMMA_CONCRETO = new BigDecimal("1.4");
  private static final BigDecimal GAMMA_ACO = new BigDecimal("1.15");
  private static final BigDecimal FYK_MPA = new BigDecimal("500");
  private static final int ESCALA = 8;

  Resultado preparar(BigDecimal larguraM, BigDecimal alturaM, BigDecimal fckMPa) {
    BigDecimal larguraMm = larguraM.multiply(new BigDecimal("1000"));
    BigDecimal alturaMm = alturaM.multiply(new BigDecimal("1000"));
    BigDecimal fcd = fckMPa.divide(GAMMA_CONCRETO, ESCALA, RoundingMode.HALF_UP);
    BigDecimal fyd = FYK_MPA.divide(GAMMA_ACO, ESCALA, RoundingMode.HALF_UP);
    BigDecimal areaMinima = larguraMm.multiply(alturaMm).multiply(taxaMinima(fckMPa));
    return new Resultado(larguraMm, alturaMm, fcd, fyd, areaMinima);
  }

  private static BigDecimal taxaMinima(BigDecimal fck) {
    return switch (fck.intValueExact()) {
      case 20, 25, 30 -> new BigDecimal("0.00150");
      case 35 -> new BigDecimal("0.00164");
      case 40 -> new BigDecimal("0.00179");
      case 45 -> new BigDecimal("0.00194");
      case 50 -> new BigDecimal("0.00208");
      default ->
          throw new IllegalArgumentException("Classe fck sem taxa normativa tabulada no perfil");
    };
  }

  record Resultado(
      BigDecimal larguraMm,
      BigDecimal alturaMm,
      BigDecimal fcd,
      BigDecimal fyd,
      BigDecimal areaMinima) {}
}
