package io.github.ralfdomingues.structify.api.material;

import java.math.BigDecimal;
import java.util.List;

public record MaterialResponse(
    String codigo,
    String nome,
    String sistemaConstrutivo,
    String unidadeEstimativa,
    BigDecimal percentualPerda,
    BigDecimal espessuraNominalMetros,
    List<BigDecimal> espessurasReferenciaMetros) {
  public MaterialResponse(
      String codigo,
      String nome,
      String sistemaConstrutivo,
      String unidadeEstimativa,
      BigDecimal percentualPerda,
      BigDecimal espessuraNominalMetros) {
    this(
        codigo,
        nome,
        sistemaConstrutivo,
        unidadeEstimativa,
        percentualPerda,
        espessuraNominalMetros,
        List.of());
  }
}
