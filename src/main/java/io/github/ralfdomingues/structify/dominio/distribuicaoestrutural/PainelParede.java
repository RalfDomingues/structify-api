package io.github.ralfdomingues.structify.dominio.distribuicaoestrutural;

import io.github.ralfdomingues.structify.dominio.estimativa.madeira.ResultadoVedacaoMadeiraPainel;
import io.github.ralfdomingues.structify.dominio.viga.ResultadoViga;
import java.math.BigDecimal;

public record PainelParede(
    int indice,
    BigDecimal inicio,
    BigDecimal fim,
    BigDecimal comprimento,
    ResultadoViga resultadoViga,
    ResultadoVedacaoMadeiraPainel resultadoVedacaoMadeira,
    BigDecimal inicioVedacao,
    BigDecimal fimVedacao,
    BigDecimal comprimentoVedacao) {
  public PainelParede(
      int indice,
      BigDecimal inicio,
      BigDecimal fim,
      BigDecimal comprimento,
      ResultadoViga resultadoViga) {
    this(indice, inicio, fim, comprimento, resultadoViga, null, inicio, fim, comprimento);
  }

  public PainelParede(
      int indice,
      BigDecimal inicio,
      BigDecimal fim,
      BigDecimal comprimento,
      ResultadoViga resultadoViga,
      ResultadoVedacaoMadeiraPainel resultadoVedacaoMadeira) {
    this(
        indice,
        inicio,
        fim,
        comprimento,
        resultadoViga,
        resultadoVedacaoMadeira,
        inicio,
        fim,
        comprimento);
  }
}
