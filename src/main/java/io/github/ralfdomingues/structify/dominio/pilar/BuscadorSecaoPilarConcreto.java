package io.github.ralfdomingues.structify.dominio.pilar;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Itera a área do pilar considerando seu peso próprio e arredonda a seção construtiva. */
final class BuscadorSecaoPilarConcreto {
  private static final BigDecimal PESO_ESPECIFICO_CONCRETO = new BigDecimal("25");
  private static final BigDecimal AREA_MINIMA = new BigDecimal("0.0360");
  private static final BigDecimal MODULO_CONSTRUTIVO = new BigDecimal("0.01");
  private static final BigDecimal GAMMA_CONCRETO_MOLDADO_LOCAL = new BigDecimal("1.35");

  Resultado buscar(
      BigDecimal alturaLivre,
      BigDecimal menorDimensao,
      BigDecimal solicitacaoViga,
      BigDecimal gammaN,
      BigDecimal gammaCorrecao,
      BigDecimal sigma) {
    BigDecimal areaAdotada = AREA_MINIMA;
    BigDecimal areaTeorica = BigDecimal.ZERO;
    BigDecimal pesoProprio = BigDecimal.ZERO;
    BigDecimal solicitacaoTotal = BigDecimal.ZERO;
    for (int iteracao = 0; iteracao < 20; iteracao++) {
      pesoProprio = areaAdotada.multiply(alturaLivre).multiply(PESO_ESPECIFICO_CONCRETO);
      solicitacaoTotal =
          solicitacaoViga.add(pesoProprio.multiply(GAMMA_CONCRETO_MOLDADO_LOCAL)).multiply(gammaN);
      areaTeorica = solicitacaoTotal.multiply(gammaCorrecao).divide(sigma, 8, RoundingMode.HALF_UP);
      BigDecimal novaArea = areaTeorica.max(AREA_MINIMA);
      BigDecimal maiorDimensao =
          arredondarParaCima(novaArea.divide(menorDimensao, 8, RoundingMode.CEILING))
              .max(menorDimensao);
      novaArea = menorDimensao.multiply(maiorDimensao);
      if (novaArea.compareTo(areaAdotada) == 0) break;
      areaAdotada = novaArea;
    }
    BigDecimal maiorDimensao = areaAdotada.divide(menorDimensao, 8, RoundingMode.HALF_UP);
    return new Resultado(areaTeorica, areaAdotada, maiorDimensao, pesoProprio, solicitacaoTotal);
  }

  private BigDecimal arredondarParaCima(BigDecimal valor) {
    return valor.divide(MODULO_CONSTRUTIVO, 0, RoundingMode.CEILING).multiply(MODULO_CONSTRUTIVO);
  }

  record Resultado(
      BigDecimal areaTeorica,
      BigDecimal areaAdotada,
      BigDecimal maiorDimensao,
      BigDecimal pesoProprio,
      BigDecimal solicitacaoTotal) {}
}
