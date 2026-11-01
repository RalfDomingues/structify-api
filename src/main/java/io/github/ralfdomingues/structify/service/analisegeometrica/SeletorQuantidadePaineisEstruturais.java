package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.RegraDistribuicaoPaineis;
import java.math.BigDecimal;
import java.util.List;

/** Seleciona a quantidade de painéis a partir dos apoios informados e da regra de distribuição. */
final class SeletorQuantidadePaineisEstruturais {
  private final RegraDistribuicaoPaineis regra = new RegraDistribuicaoPaineis();

  int selecionar(BigDecimal comprimento, List<BigDecimal> apoios, boolean possuiEstruturaCompleta) {
    return !apoios.isEmpty()
        ? apoios.size() + 1
        : possuiEstruturaCompleta ? regra.calcularQuantidadePaineis(comprimento) : 1;
  }
}
