package io.github.ralfdomingues.structify.dominio.distribuicaoestrutural;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RegraDistribuicaoPaineisTest {

  private final RegraDistribuicaoPaineis regra = new RegraDistribuicaoPaineis();

  @ParameterizedTest
  @CsvSource({"3, 1", "7, 1", "8, 2", "12, 3", "20, 4", "70, 16"})
  void deveEscolherPaineisProximosDoComprimentoEconomico(
      String comprimento, int quantidadeEsperada) {
    assertThat(regra.calcularQuantidadePaineis(new BigDecimal(comprimento)))
        .isEqualTo(quantidadeEsperada);
  }
}
