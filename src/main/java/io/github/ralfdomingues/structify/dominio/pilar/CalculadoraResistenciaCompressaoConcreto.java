package io.github.ralfdomingues.structify.dominio.pilar;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Limite axial da seção para perfil interno com 2 % de aço CA-50. */
public final class CalculadoraResistenciaCompressaoConcreto {
  private static final BigDecimal GAMMA_C = new BigDecimal("1.4");
  private static final BigDecimal GAMMA_S = new BigDecimal("1.15");
  private static final BigDecimal FYK_MPA = new BigDecimal("500");
  private static final BigDecimal TAXA_ACO = new BigDecimal("0.02");
  private static final BigDecimal ALFA_C = new BigDecimal("0.85");
  private static final BigDecimal MPAM2_PARA_KN = new BigDecimal("1000");

  public ResultadoLimiteCarga calcular(
      BigDecimal solicitacaoKN, BigDecimal areaBrutaM2, BigDecimal fckMPa) {
    if (solicitacaoKN == null
        || solicitacaoKN.signum() < 0
        || areaBrutaM2 == null
        || areaBrutaM2.signum() <= 0
        || fckMPa == null
        || fckMPa.signum() <= 0) {
      throw new IllegalArgumentException("Solicitação, área e fck do pilar devem ser válidos");
    }
    if (!fckAdmitido(fckMPa))
      return new ResultadoLimiteCarga(
          "DADOS_INSUFICIENTES",
          solicitacaoKN,
          null,
          false,
          "PERFIL_INTERNO_CONCRETO_CA50_2%",
          "ABNT NBR 6118:2023 + Emenda 1:2026, perfil axial interno.",
          "O perfil foi delimitado às classes C20 a C50, em intervalos de 5 MPa.");
    BigDecimal areaAco = areaBrutaM2.multiply(TAXA_ACO);
    BigDecimal areaConcreto = areaBrutaM2.subtract(areaAco);
    BigDecimal fcd = fckMPa.divide(GAMMA_C, 10, RoundingMode.HALF_UP);
    BigDecimal fyd = FYK_MPA.divide(GAMMA_S, 10, RoundingMode.HALF_UP);
    BigDecimal limite =
        ALFA_C
            .multiply(fcd)
            .multiply(areaConcreto)
            .add(fyd.multiply(areaAco))
            .multiply(MPAM2_PARA_KN);
    return new ResultadoLimiteCarga(
        "CALCULADO_COMPARAVEL",
        solicitacaoKN,
        limite,
        limite.compareTo(solicitacaoKN) >= 0,
        "PERFIL_INTERNO_CONCRETO_CA50_2%",
        "ABNT NBR 6118:2023 + Emenda 1:2026, 8.2.10, 8.3.6, 12.3 e 17.2; perfil interno CA-50 com 2 % de armadura.",
        "Limite didático da seção sob compressão axial centrada, calculado independentemente da solicitação. Não verifica excentricidade, interação N-M, esbeltez, efeitos de segunda ordem, disposição das barras, ligações ou estabilidade do pilar.");
  }

  private static boolean fckAdmitido(BigDecimal fck) {
    return fck.stripTrailingZeros().scale() <= 0
        && fck.intValue() >= 20
        && fck.intValue() <= 50
        && fck.intValue() % 5 == 0;
  }
}
