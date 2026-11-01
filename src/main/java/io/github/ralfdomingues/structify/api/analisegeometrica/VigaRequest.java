package io.github.ralfdomingues.structify.api.analisegeometrica;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record VigaRequest(
    @DecimalMin(value = "0.12", message = "largura da viga deve ser de pelo menos 0,12 m")
        BigDecimal largura,
    @DecimalMin(value = "20", message = "classe do concreto deve ser de pelo menos C20")
        BigDecimal fck,
    @DecimalMin(value = "0.0", inclusive = true, message = "carga da laje não pode ser negativa")
        BigDecimal cargaLajePorArea,
    @Positive(message = "área de influência da laje deve ser maior que zero")
        BigDecimal areaInfluenciaLaje,
    @Positive(message = "vão da laje deve ser maior que zero") BigDecimal vaoLaje,
    @Positive(message = "espessura da laje deve ser maior que zero") BigDecimal espessuraLaje,
    String tipoUsoLaje,
    @DecimalMin(
            value = "0.0",
            inclusive = true,
            message = "sobrecarga personalizada não pode ser negativa")
        BigDecimal sobrecargaPersonalizadaLaje,
    @DecimalMin(value = "0.0", inclusive = true, message = "carga adicional não pode ser negativa")
        BigDecimal cargaAdicionalLinear,
    String naturezaCargaAdicional) {
  public boolean possuiDadosLaje() {
    return cargaLajePorArea != null
        || areaInfluenciaLaje != null
        || vaoLaje != null
        || espessuraLaje != null
        || tipoUsoLaje != null
        || sobrecargaPersonalizadaLaje != null;
  }
}
