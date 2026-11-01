package io.github.ralfdomingues.structify.dominio.madeira;

import io.github.ralfdomingues.structify.dominio.estimativa.madeira.ResultadoVedacaoMadeiraPainel;
import java.math.BigDecimal;
import java.util.List;

/** Elementos calculados do trecho de madeira, independentes do renderizador. */
public record ResultadoCasaAraucaria(
    List<Painel> paineis,
    InventarioEstruturaMadeira.Resultado inventarioEstrutura,
    CalculadoraEstruturaMadeira.Resultado solicitacoes,
    CalculadoraPisoMadeira.Resultado pisoSuperior,
    BigDecimal volumeVedacao,
    BigDecimal volumeTotalMadeira,
    String fonte,
    String hipotese,
    String limitacoes) {
  public record Painel(
      int indice,
      BigDecimal inicio,
      BigDecimal fim,
      BigDecimal inicioVedacao,
      BigDecimal fimVedacao,
      ResultadoVedacaoMadeiraPainel vedacao) {}
}
