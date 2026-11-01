package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;

public record EntradaViga(
    BigDecimal largura,
    BigDecimal fck,
    BigDecimal cargaLajePorArea,
    BigDecimal areaInfluenciaLaje,
    BigDecimal vaoLaje,
    BigDecimal espessuraLaje,
    String tipoUsoLaje,
    BigDecimal sobrecargaPersonalizadaLaje,
    BigDecimal cargaAdicionalLinear,
    String naturezaCargaAdicional) {
  public EntradaViga(
      BigDecimal largura,
      BigDecimal fck,
      BigDecimal cargaLajePorArea,
      BigDecimal areaInfluenciaLaje,
      BigDecimal espessuraLaje,
      String tipoUsoLaje,
      BigDecimal sobrecargaPersonalizadaLaje,
      BigDecimal cargaAdicionalLinear,
      String naturezaCargaAdicional) {
    this(
        largura,
        fck,
        cargaLajePorArea,
        areaInfluenciaLaje,
        null,
        espessuraLaje,
        tipoUsoLaje,
        sobrecargaPersonalizadaLaje,
        cargaAdicionalLinear,
        naturezaCargaAdicional);
  }

  public EntradaViga(
      BigDecimal largura,
      BigDecimal fck,
      BigDecimal cargaLajePorArea,
      BigDecimal areaInfluenciaLaje,
      BigDecimal cargaAdicionalLinear) {
    this(
        largura,
        fck,
        cargaLajePorArea,
        areaInfluenciaLaje,
        null,
        null,
        null,
        null,
        cargaAdicionalLinear,
        null);
  }
}
