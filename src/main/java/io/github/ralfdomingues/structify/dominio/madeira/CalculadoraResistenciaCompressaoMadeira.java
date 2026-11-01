package io.github.ralfdomingues.structify.dominio.madeira;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Limite axial da seção para um perfil didático C14; não é a capacidade completa do esteio. */
public final class CalculadoraResistenciaCompressaoMadeira {
  private static final BigDecimal FC0K_MPA = new BigDecimal("16");
  private static final BigDecimal KMOD1 = new BigDecimal("0.70");
  private static final BigDecimal KMOD2 = new BigDecimal("0.70");
  private static final BigDecimal GAMMA_M = new BigDecimal("1.4");
  private static final BigDecimal MPAM2_PARA_KN = new BigDecimal("1000");

  public ResultadoLimiteCarga calcular(
      BigDecimal solicitacaoKN, BigDecimal larguraM, BigDecimal profundidadeM) {
    if (solicitacaoKN == null
        || solicitacaoKN.signum() < 0
        || larguraM == null
        || larguraM.signum() <= 0
        || profundidadeM == null
        || profundidadeM.signum() <= 0) {
      throw new IllegalArgumentException(
          "Solicitação e seção do esteio devem ser não negativas e positivas, respectivamente");
    }
    BigDecimal resistenciaCalculoMPa =
        FC0K_MPA.multiply(KMOD1).multiply(KMOD2).divide(GAMMA_M, 10, RoundingMode.HALF_UP);
    BigDecimal limiteKN =
        larguraM.multiply(profundidadeM).multiply(resistenciaCalculoMPa).multiply(MPAM2_PARA_KN);
    return new ResultadoLimiteCarga(
        "CALCULADO_COMPARAVEL",
        solicitacaoKN,
        limiteKN,
        limiteKN.compareTo(solicitacaoKN) >= 0,
        "PERFIL_INTERNO_C14_COMPRIMIDO",
        "ABNT NBR 7190-1:2022, Tabela 3, 5.8.4, 5.8.5 e 6.3.3.",
        "Limite da seção à compressão paralela às fibras: Nc,Rd = A × fc0,d. Perfil interno C14, longa duração e classe de umidade 4; não caracteriza a madeira real. Não verifica estabilidade do esteio, excentricidade, flexocompressão, ligações ou apoios.");
  }
}
