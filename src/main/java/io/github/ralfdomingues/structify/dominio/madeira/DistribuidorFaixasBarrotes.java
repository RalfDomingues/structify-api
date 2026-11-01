package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Divide o comprimento do piso em faixas tributárias iguais para os barrotes. */
final class DistribuidorFaixasBarrotes {
  List<Faixa> distribuir(BigDecimal comprimento, BigDecimal espacamentoMaximo) {
    int quantidade = comprimento.divide(espacamentoMaximo, 0, RoundingMode.CEILING).intValueExact();
    BigDecimal larguraFaixa =
        comprimento.divide(BigDecimal.valueOf(quantidade), 12, RoundingMode.HALF_UP);
    List<Faixa> faixas = new ArrayList<>();
    for (int indice = 0; indice < quantidade; indice++) {
      BigDecimal inicio = larguraFaixa.multiply(BigDecimal.valueOf(indice));
      BigDecimal fim =
          indice == quantidade - 1
              ? comprimento
              : larguraFaixa.multiply(BigDecimal.valueOf(indice + 1));
      BigDecimal largura = fim.subtract(inicio);
      BigDecimal posicao = inicio.add(fim).divide(BigDecimal.valueOf(2), 12, RoundingMode.HALF_UP);
      faixas.add(new Faixa(largura, posicao));
    }
    return List.copyOf(faixas);
  }

  record Faixa(BigDecimal largura, BigDecimal posicao) {}
}
