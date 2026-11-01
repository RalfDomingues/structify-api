package io.github.ralfdomingues.structify.dominio.pilar;

import java.math.BigDecimal;

/** Deriva os fatores normativos e a tensão ideal usados no dimensionamento do pilar. */
final class CalculadorParametrosDimensionamentoPilar {
  private static final BigDecimal KGF_CM2_PARA_KN_M2 = new BigDecimal("98.0665");
  private final ValidadorEntradaPilarConcreto validador;

  CalculadorParametrosDimensionamentoPilar(ValidadorEntradaPilarConcreto validador) {
    this.validador = validador;
  }

  Parametros calcular(EntradaPilar entrada, BigDecimal fck) {
    BigDecimal menorDimensao =
        entrada.menorDimensao() == null ? validador.dimensaoUsual() : entrada.menorDimensao();
    BigDecimal gammaN = calcularGammaN(menorDimensao);
    BigDecimal gammaCorrecao = validador.correcaoPosicao(entrada.posicao());
    BigDecimal sigma = validador.tensaoIdeal(fck).multiply(KGF_CM2_PARA_KN_M2);
    return new Parametros(menorDimensao, gammaN, gammaCorrecao, sigma);
  }

  private BigDecimal calcularGammaN(BigDecimal dimensaoMetros) {
    if (dimensaoMetros.compareTo(validador.dimensaoUsual()) >= 0) return BigDecimal.ONE.setScale(2);
    BigDecimal centimetros = dimensaoMetros.multiply(new BigDecimal("100"));
    return new BigDecimal("1.95").subtract(new BigDecimal("0.05").multiply(centimetros));
  }

  record Parametros(
      BigDecimal menorDimensao,
      BigDecimal gammaN,
      BigDecimal gammaCorrecao,
      BigDecimal sigmaKNM2) {}
}
