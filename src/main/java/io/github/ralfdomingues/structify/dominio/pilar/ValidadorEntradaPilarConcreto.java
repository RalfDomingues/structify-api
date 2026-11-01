package io.github.ralfdomingues.structify.dominio.pilar;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import java.math.BigDecimal;
import java.util.Map;

/** Valida dimensões, posição e classes de concreto aceitas no pré-dimensionamento do pilar. */
final class ValidadorEntradaPilarConcreto {
  private static final BigDecimal DIMENSAO_USUAL = new BigDecimal("0.19");
  private static final BigDecimal DIMENSAO_EXCEPCIONAL_MINIMA = new BigDecimal("0.14");
  private static final Map<String, BigDecimal> SIGMA_ID =
      Map.of(
          "20",
          new BigDecimal("203"),
          "25",
          new BigDecimal("233"),
          "30",
          new BigDecimal("263"),
          "35",
          new BigDecimal("293"),
          "40",
          new BigDecimal("322"),
          "45",
          new BigDecimal("352"),
          "50",
          new BigDecimal("382"));
  private static final Map<String, BigDecimal> CORRECAO_POSICAO =
      Map.of(
          "INTERMEDIARIO",
          new BigDecimal("1.5"),
          "EXTREMIDADE",
          new BigDecimal("2.0"),
          "CANTO",
          new BigDecimal("4.0"));

  void validar(EntradaPilar entrada, BigDecimal fck) {
    if (entrada.alturaLivre() == null || entrada.alturaLivre().compareTo(BigDecimal.ZERO) <= 0)
      throw new AnaliseGeometricaInvalidaException(
          "A altura livre do pilar deve ser maior que zero");
    if (!CORRECAO_POSICAO.containsKey(entrada.posicao()))
      throw new AnaliseGeometricaInvalidaException(
          "A posição do pilar deve ser intermediário, extremidade ou canto");
    BigDecimal dimensao =
        entrada.menorDimensao() == null ? DIMENSAO_USUAL : entrada.menorDimensao();
    if (dimensao.compareTo(DIMENSAO_EXCEPCIONAL_MINIMA) < 0)
      throw new AnaliseGeometricaInvalidaException(
          "A menor dimensão do pilar não pode ser inferior a 14 cm");
    if (fck == null || !SIGMA_ID.containsKey(fck.stripTrailingZeros().toPlainString()))
      throw new AnaliseGeometricaInvalidaException(
          "PILAR-GEO-001 aceita classes de concreto C20 a C50, em intervalos de 5 MPa");
  }

  BigDecimal dimensaoUsual() {
    return DIMENSAO_USUAL;
  }

  BigDecimal correcaoPosicao(String posicao) {
    return CORRECAO_POSICAO.get(posicao);
  }

  BigDecimal tensaoIdeal(BigDecimal fck) {
    return SIGMA_ID.get(fck.stripTrailingZeros().toPlainString());
  }
}
