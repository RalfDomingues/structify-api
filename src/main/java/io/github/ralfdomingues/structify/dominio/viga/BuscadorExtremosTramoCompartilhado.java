package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Busca extremos de cortante e momento incluindo as raízes do cortante no tramo. */
final class BuscadorExtremosTramoCompartilhado {
  private static final int ESCALA = 18;
  private static final BigDecimal DOIS = BigDecimal.valueOf(2);

  Extremos calcular(BigDecimal reacaoA, BigDecimal vao, List<CargaTramoCompartilhado> cargas) {
    List<BigDecimal> pontos = new ArrayList<>(List.of(BigDecimal.ZERO, vao));
    for (CargaTramoCompartilhado carga : cargas) {
      if (carga.inicio().signum() > 0) pontos.add(carga.inicio());
      if (carga.fim().compareTo(vao) < 0) pontos.add(carga.fim());
    }
    pontos = pontos.stream().distinct().sorted().toList();
    List<BigDecimal> raizes = new ArrayList<>();
    for (int indice = 1; indice < pontos.size(); indice++) {
      BigDecimal esquerda = pontos.get(indice - 1);
      BigDecimal direita = pontos.get(indice);
      BigDecimal cortanteEsquerda = cortante(reacaoA, cargas, esquerda);
      BigDecimal cortanteDireita = cortante(reacaoA, cargas, direita);
      if (cortanteEsquerda.signum() == 0) raizes.add(esquerda);
      if (cortanteEsquerda.signum() * cortanteDireita.signum() < 0) {
        for (int iteracao = 0; iteracao < 48; iteracao++) {
          BigDecimal meio = esquerda.add(direita).divide(DOIS, ESCALA, RoundingMode.HALF_UP);
          if (cortante(reacaoA, cargas, esquerda).signum()
                  * cortante(reacaoA, cargas, meio).signum()
              <= 0) direita = meio;
          else esquerda = meio;
        }
        raizes.add(esquerda.add(direita).divide(DOIS, ESCALA, RoundingMode.HALF_UP));
      }
    }
    if (cortante(reacaoA, cargas, vao).signum() == 0) raizes.add(vao);
    BigDecimal momentoMaximo =
        pontos.stream()
            .map(ponto -> momento(reacaoA, cargas, ponto))
            .max(BigDecimal::compareTo)
            .orElse(BigDecimal.ZERO);
    for (BigDecimal raiz : raizes)
      momentoMaximo = momentoMaximo.max(momento(reacaoA, cargas, raiz));
    BigDecimal cortanteMaximo =
        pontos.stream()
            .map(ponto -> cortante(reacaoA, cargas, ponto).abs())
            .max(BigDecimal::compareTo)
            .orElse(BigDecimal.ZERO);
    return new Extremos(momentoMaximo, cortanteMaximo);
  }

  private BigDecimal cortante(
      BigDecimal reacaoA, List<CargaTramoCompartilhado> cargas, BigDecimal posicao) {
    BigDecimal aplicado = BigDecimal.ZERO;
    for (CargaTramoCompartilhado carga : cargas) {
      BigDecimal trecho = posicao.min(carga.fim()).subtract(carga.inicio()).max(BigDecimal.ZERO);
      if (trecho.signum() == 0) continue;
      BigDecimal inclinacao =
          carga
              .qFim()
              .subtract(carga.qInicio())
              .divide(carga.fim().subtract(carga.inicio()), ESCALA, RoundingMode.HALF_UP);
      aplicado =
          aplicado.add(
              carga
                  .qInicio()
                  .multiply(trecho)
                  .add(
                      inclinacao
                          .multiply(trecho.pow(2))
                          .divide(DOIS, ESCALA, RoundingMode.HALF_UP)));
    }
    return reacaoA.subtract(aplicado);
  }

  private BigDecimal momento(
      BigDecimal reacaoA, List<CargaTramoCompartilhado> cargas, BigDecimal posicao) {
    BigDecimal momentoCargas = BigDecimal.ZERO;
    for (CargaTramoCompartilhado carga : cargas) {
      BigDecimal trecho = posicao.min(carga.fim()).subtract(carga.inicio()).max(BigDecimal.ZERO);
      if (trecho.signum() == 0) continue;
      BigDecimal inclinacao =
          carga
              .qFim()
              .subtract(carga.qInicio())
              .divide(carga.fim().subtract(carga.inicio()), ESCALA, RoundingMode.HALF_UP);
      BigDecimal termoUniforme =
          posicao
              .subtract(carga.inicio())
              .multiply(carga.qInicio())
              .multiply(trecho)
              .subtract(
                  carga
                      .qInicio()
                      .multiply(trecho.pow(2))
                      .divide(DOIS, ESCALA, RoundingMode.HALF_UP));
      BigDecimal termoVariavel =
          inclinacao.multiply(
              posicao
                  .subtract(carga.inicio())
                  .multiply(trecho.pow(2))
                  .divide(DOIS, ESCALA, RoundingMode.HALF_UP)
                  .subtract(
                      trecho.pow(3).divide(BigDecimal.valueOf(3), ESCALA, RoundingMode.HALF_UP)));
      momentoCargas = momentoCargas.add(termoUniforme.add(termoVariavel));
    }
    return reacaoA.multiply(posicao).subtract(momentoCargas);
  }

  record Extremos(BigDecimal momentoMaximo, BigDecimal cortanteMaximo) {}
}
