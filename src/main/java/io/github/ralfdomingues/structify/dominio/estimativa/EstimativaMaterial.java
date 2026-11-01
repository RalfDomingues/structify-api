package io.github.ralfdomingues.structify.dominio.estimativa;

import java.math.BigDecimal;
import java.util.List;

public record EstimativaMaterial(
    String codigoMaterial,
    String nomeMaterial,
    BigDecimal quantidade,
    String unidade,
    BigDecimal percentualPerda,
    String memoriaCalculo,
    List<EstimativaComponente> componentes,
    boolean aplicavel,
    String motivoNaoAplicabilidade,
    String aviso,
    BigDecimal espessuraReferenciaMetros) {
  public EstimativaMaterial(
      String codigoMaterial,
      String nomeMaterial,
      BigDecimal quantidade,
      String unidade,
      BigDecimal percentualPerda,
      String memoriaCalculo,
      List<EstimativaComponente> componentes,
      boolean aplicavel,
      String motivoNaoAplicabilidade,
      String aviso) {
    this(
        codigoMaterial,
        nomeMaterial,
        quantidade,
        unidade,
        percentualPerda,
        memoriaCalculo,
        componentes,
        aplicavel,
        motivoNaoAplicabilidade,
        aviso,
        null);
  }

  public EstimativaMaterial(
      String codigoMaterial,
      String nomeMaterial,
      BigDecimal quantidade,
      String unidade,
      BigDecimal percentualPerda,
      String memoriaCalculo,
      List<EstimativaComponente> componentes) {
    this(
        codigoMaterial,
        nomeMaterial,
        quantidade,
        unidade,
        percentualPerda,
        memoriaCalculo,
        componentes,
        true,
        "",
        "");
  }

  public EstimativaMaterial(
      String codigoMaterial,
      String nomeMaterial,
      BigDecimal quantidade,
      String unidade,
      BigDecimal percentualPerda,
      String memoriaCalculo) {
    this(
        codigoMaterial,
        nomeMaterial,
        quantidade,
        unidade,
        percentualPerda,
        memoriaCalculo,
        List.of(),
        true,
        "",
        "");
  }
}
