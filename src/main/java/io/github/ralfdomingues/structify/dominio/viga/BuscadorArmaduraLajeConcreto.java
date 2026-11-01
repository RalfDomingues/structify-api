package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Escolhe o menor diâmetro publicado que atende à armadura mínima e aos limites geométricos. */
final class BuscadorArmaduraLajeConcreto {
  private static final BigDecimal GAMMA_C = new BigDecimal("1.4");
  private static final BigDecimal GAMMA_S = new BigDecimal("1.15");
  private static final BigDecimal FYK_MPA = new BigDecimal("500");
  private static final BigDecimal ALFA_C = new BigDecimal("0.85");
  private static final BigDecimal LAMBDA = new BigDecimal("0.8");
  private static final BigDecimal LARGURA_FAIXA_MM = new BigDecimal("1000");
  private static final BigDecimal COBRIMENTO_MM = new BigDecimal("20");
  private static final BigDecimal ESPACAMENTO_MM = new BigDecimal("200");
  private static final List<BigDecimal> DIAMETROS_MM =
      List.of(
          new BigDecimal("6.3"), new BigDecimal("8"), new BigDecimal("10"), new BigDecimal("12.5"));
  private static final int ESCALA = 10;

  boolean fckAdmitido(BigDecimal fck) {
    return fck.stripTrailingZeros().scale() <= 0
        && fck.intValue() >= 20
        && fck.intValue() <= 50
        && fck.intValue() % 5 == 0;
  }

  Candidato buscar(BigDecimal espessuraM, BigDecimal fckMPa) {
    BigDecimal h = espessuraM.multiply(new BigDecimal("1000"));
    BigDecimal fcd = fckMPa.divide(GAMMA_C, ESCALA, RoundingMode.HALF_UP);
    BigDecimal fyd = FYK_MPA.divide(GAMMA_S, ESCALA, RoundingMode.HALF_UP);
    BigDecimal asMin = LARGURA_FAIXA_MM.multiply(h).multiply(taxaMinima(fckMPa));
    for (BigDecimal phi : DIAMETROS_MM) {
      BigDecimal areaBarra =
          BigDecimal.valueOf(Math.PI)
              .multiply(phi.pow(2))
              .divide(new BigDecimal("4"), ESCALA, RoundingMode.HALF_UP);
      BigDecimal areaAco =
          areaBarra.multiply(LARGURA_FAIXA_MM).divide(ESPACAMENTO_MM, ESCALA, RoundingMode.HALF_UP);
      if (areaAco.compareTo(asMin) < 0) continue;
      BigDecimal d =
          h.subtract(COBRIMENTO_MM)
              .subtract(phi.divide(new BigDecimal("2"), ESCALA, RoundingMode.HALF_UP));
      if (d.signum() <= 0) continue;
      BigDecimal x =
          areaAco
              .multiply(fyd)
              .divide(
                  ALFA_C.multiply(fcd).multiply(LAMBDA).multiply(LARGURA_FAIXA_MM),
                  ESCALA,
                  RoundingMode.HALF_UP);
      if (x.divide(d, ESCALA, RoundingMode.HALF_UP).compareTo(new BigDecimal("0.45")) > 0) continue;
      BigDecimal mrd =
          areaAco
              .multiply(fyd)
              .multiply(d.subtract(x.multiply(new BigDecimal("0.4"))))
              .divide(new BigDecimal("1000000"), ESCALA, RoundingMode.HALF_UP);
      return new Candidato(phi, mrd);
    }
    return null;
  }

  private BigDecimal taxaMinima(BigDecimal fck) {
    return switch (fck.intValueExact()) {
      case 20, 25, 30 -> new BigDecimal("0.00150");
      case 35 -> new BigDecimal("0.00164");
      case 40 -> new BigDecimal("0.00179");
      case 45 -> new BigDecimal("0.00194");
      case 50 -> new BigDecimal("0.00208");
      default -> throw new IllegalArgumentException("Classe fck sem taxa mínima tabulada");
    };
  }

  record Candidato(BigDecimal diametro, BigDecimal momentoResistente) {}
}
