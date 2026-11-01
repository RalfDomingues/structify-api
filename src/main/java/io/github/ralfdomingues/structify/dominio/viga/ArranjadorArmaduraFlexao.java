package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Gera arranjos de barras que cabem na seção e atendem à área mínima de aço. */
final class ArranjadorArmaduraFlexao {
  private static final BigDecimal COBRIMENTO_MM = new BigDecimal("30");
  private static final BigDecimal ESTRIBO_MM = new BigDecimal("6.3");
  private static final BigDecimal AGREGADO_MAX_MM = new BigDecimal("19");
  private static final BigDecimal ESPACAMENTO_MIN_MM = new BigDecimal("22.8");
  private static final int ESCALA = 8;
  private static final int MAX_CAMADAS_PRELIMINARES = 2;
  private static final List<BigDecimal> DIAMETROS_MM =
      List.of(
          new BigDecimal("8"),
          new BigDecimal("10"),
          new BigDecimal("12.5"),
          new BigDecimal("16"),
          new BigDecimal("20"),
          new BigDecimal("25"),
          new BigDecimal("32"));

  List<Arranjo> gerar(BigDecimal largura, BigDecimal altura, BigDecimal areaMinima) {
    List<Arranjo> arranjos = new ArrayList<>();
    for (BigDecimal phi : DIAMETROS_MM) {
      BigDecimal larguraUtil =
          largura.subtract(COBRIMENTO_MM.add(ESTRIBO_MM).multiply(BigDecimal.valueOf(2)));
      BigDecimal larguraEntreEixosDisponivel = larguraUtil.subtract(phi);
      int barrasPorCamada =
          larguraEntreEixosDisponivel
              .add(ESPACAMENTO_MIN_MM)
              .divide(phi.add(ESPACAMENTO_MIN_MM), 0, RoundingMode.FLOOR)
              .intValue();
      if (barrasPorCamada < 2) continue;
      BigDecimal areaBarra =
          BigDecimal.valueOf(Math.PI)
              .multiply(phi.pow(2))
              .divide(BigDecimal.valueOf(4), ESCALA, RoundingMode.HALF_UP);
      BigDecimal espacamentoVertical =
          new BigDecimal("20").max(phi).max(AGREGADO_MAX_MM.multiply(new BigDecimal("0.5")));
      BigDecimal passoCamada = phi.add(espacamentoVertical);
      int maxCamadas =
          altura
              .subtract(COBRIMENTO_MM.multiply(BigDecimal.valueOf(2)))
              .divide(passoCamada, 0, RoundingMode.FLOOR)
              .intValue();
      for (int quantidade = 2;
          quantidade
              <= barrasPorCamada * Math.min(MAX_CAMADAS_PRELIMINARES, Math.max(1, maxCamadas));
          quantidade++) {
        BigDecimal area = areaBarra.multiply(BigDecimal.valueOf(quantidade));
        if (area.compareTo(areaMinima) < 0) continue;
        int camadas = (quantidade + barrasPorCamada - 1) / barrasPorCamada;
        BigDecimal raio = phi.divide(BigDecimal.valueOf(2), ESCALA, RoundingMode.HALF_UP);
        BigDecimal ultimaCamadaCentro =
            COBRIMENTO_MM
                .add(ESTRIBO_MM)
                .add(raio)
                .add(passoCamada.multiply(BigDecimal.valueOf(camadas - 1)));
        if (ultimaCamadaCentro.add(raio).compareTo(altura.subtract(COBRIMENTO_MM)) > 0) continue;
        BigDecimal dEfetivo =
            profundidadeEfetiva(altura, phi, quantidade, barrasPorCamada, passoCamada, area);
        arranjos.add(new Arranjo(phi, quantidade, camadas, area, dEfetivo));
      }
    }
    return List.copyOf(arranjos);
  }

  private static BigDecimal profundidadeEfetiva(
      BigDecimal altura,
      BigDecimal diametro,
      int quantidade,
      int barrasPorCamada,
      BigDecimal passoCamada,
      BigDecimal areaTotal) {
    BigDecimal centroPrimeira =
        COBRIMENTO_MM
            .add(ESTRIBO_MM)
            .add(diametro.divide(BigDecimal.valueOf(2), ESCALA, RoundingMode.HALF_UP));
    BigDecimal somaAreaDistancia = BigDecimal.ZERO;
    int restantes = quantidade;
    int camada = 0;
    while (restantes > 0) {
      int nestaCamada = Math.min(restantes, barrasPorCamada);
      BigDecimal areaCamada =
          BigDecimal.valueOf(Math.PI)
              .multiply(diametro.pow(2))
              .divide(BigDecimal.valueOf(4), ESCALA, RoundingMode.HALF_UP)
              .multiply(BigDecimal.valueOf(nestaCamada));
      BigDecimal dCamada =
          altura.subtract(centroPrimeira.add(passoCamada.multiply(BigDecimal.valueOf(camada))));
      somaAreaDistancia = somaAreaDistancia.add(areaCamada.multiply(dCamada));
      restantes -= nestaCamada;
      camada++;
    }
    return somaAreaDistancia.divide(areaTotal, ESCALA, RoundingMode.HALF_UP);
  }

  record Arranjo(
      BigDecimal diametro,
      int quantidade,
      int camadas,
      BigDecimal area,
      BigDecimal profundidadeEfetiva) {}
}
