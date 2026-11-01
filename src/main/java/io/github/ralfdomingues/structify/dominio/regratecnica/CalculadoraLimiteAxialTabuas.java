package io.github.ralfdomingues.structify.dominio.regratecnica;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/** Modelo mecânico condicional de uma faixa íntegra de tábuas verticais. */
public final class CalculadoraLimiteAxialTabuas {
  private static final BigDecimal PI_QUADRADO = new BigDecimal("9.869604401089358");
  private static final BigDecimal MPAM2_PARA_KN = new BigDecimal("1000");
  private static final BigDecimal GPAM2_PARA_KN = new BigDecimal("1000000");

  public Resultado calcular(
      BigDecimal alturaM, BigDecimal espessuraTabuaM, BigDecimal fc0kMPa, BigDecimal e005GPa) {
    if (alturaM == null
        || alturaM.signum() <= 0
        || espessuraTabuaM == null
        || espessuraTabuaM.signum() <= 0
        || fc0kMPa == null
        || fc0kMPa.signum() <= 0
        || e005GPa == null
        || e005GPa.signum() <= 0) {
      throw new IllegalArgumentException("Altura, bitola e propriedades C14 devem ser positivas");
    }
    BigDecimal areaM2PorM = espessuraTabuaM;
    BigDecimal inerciaM4PorM =
        espessuraTabuaM.pow(3).divide(new BigDecimal("12"), 16, RoundingMode.HALF_UP);
    BigDecimal limiteSecaoKNPorM = areaM2PorM.multiply(fc0kMPa).multiply(MPAM2_PARA_KN);
    BigDecimal limiteEulerKNPorM =
        PI_QUADRADO
            .multiply(e005GPa)
            .multiply(GPAM2_PARA_KN)
            .multiply(inerciaM4PorM)
            .divide(alturaM.pow(2), 8, RoundingMode.HALF_UP);
    BigDecimal esbeltez =
        alturaM
            .multiply(new BigDecimal("12").sqrt(MathContext.DECIMAL64))
            .divide(espessuraTabuaM, 2, RoundingMode.HALF_UP);
    return new Resultado(
        areaM2PorM,
        inerciaM4PorM,
        limiteSecaoKNPorM,
        limiteEulerKNPorM,
        limiteSecaoKNPorM.min(limiteEulerKNPorM),
        esbeltez);
  }

  public record Resultado(
      BigDecimal areaM2PorM,
      BigDecimal inerciaM4PorM,
      BigDecimal limiteSecaoKNPorM,
      BigDecimal limiteEulerKNPorM,
      BigDecimal limiteTeoricoKNPorM,
      BigDecimal esbeltez) {}
}
