package io.github.ralfdomingues.structify.dominio.distribuicaoestrutural;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * PAINEL-GEO-001. Fonte: Melo (2013), diretrizes de concepcao estrutural. Faixa de referencia de 3
 * m a 7 m entre pilares e distancia economica de 4,5 m.
 */
public class RegraDistribuicaoPaineis {

  public static final BigDecimal COMPRIMENTO_MINIMO_REFERENCIA = new BigDecimal("3.0");
  public static final BigDecimal COMPRIMENTO_MAXIMO_REFERENCIA = new BigDecimal("7.0");
  public static final BigDecimal COMPRIMENTO_ALVO = new BigDecimal("4.5");

  public int calcularQuantidadePaineis(BigDecimal comprimentoParede) {
    if (comprimentoParede.compareTo(COMPRIMENTO_MAXIMO_REFERENCIA) <= 0) return 1;

    int minimo =
        comprimentoParede
            .divide(COMPRIMENTO_MAXIMO_REFERENCIA, 0, RoundingMode.CEILING)
            .intValueExact();
    int maximo =
        comprimentoParede
            .divide(COMPRIMENTO_MINIMO_REFERENCIA, 0, RoundingMode.FLOOR)
            .intValueExact();
    int escolhido = minimo;
    BigDecimal menorDiferenca = null;
    for (int quantidade = minimo; quantidade <= maximo; quantidade++) {
      BigDecimal comprimentoPainel =
          comprimentoParede.divide(BigDecimal.valueOf(quantidade), 8, RoundingMode.HALF_UP);
      BigDecimal diferenca = comprimentoPainel.subtract(COMPRIMENTO_ALVO).abs();
      if (menorDiferenca == null || diferenca.compareTo(menorDiferenca) < 0) {
        menorDiferenca = diferenca;
        escolhido = quantidade;
      }
    }
    return escolhido;
  }
}
