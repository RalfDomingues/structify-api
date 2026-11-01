package io.github.ralfdomingues.structify.api.analisegeometrica;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record AnaliseGeometricaRequest(
    @NotNull(message = "comprimento é obrigatório")
        @Positive(message = "comprimento deve ser maior que zero")
        @DecimalMax(value = "1000", message = "comprimento não pode exceder 1000 m")
        BigDecimal comprimento,
    @NotNull(message = "altura é obrigatória")
        @Positive(message = "altura deve ser maior que zero")
        @DecimalMax(value = "100", message = "altura não pode exceder 100 m")
        BigDecimal altura,
    @NotNull(message = "espessura é obrigatória")
        @Positive(message = "espessura deve ser maior que zero")
        @DecimalMax(value = "10", message = "espessura não pode exceder 10 m")
        BigDecimal espessura,
    @NotBlank(message = "material é obrigatório") String codigoMaterial,
    @Size(max = 100, message = "a análise não pode exceder 100 aberturas")
        List<@jakarta.validation.Valid AberturaRequest> aberturas,
    @jakarta.validation.Valid VigaRequest viga,
    @jakarta.validation.Valid PilarRequest pilar,
    @jakarta.validation.Valid EstruturaMadeiraRequest estruturaMadeira,
    @Size(max = 100, message = "a análise não pode exceder 100 posições de apoio")
        List<@NotNull @Positive BigDecimal> posicoesApoiosIntermediarios) {
  @jakarta.validation.constraints.AssertTrue(
      message = "a soma das quantidades de aberturas não pode exceder 100")
  public boolean isQuantidadeTotalAberturasValida() {
    return aberturas == null
        || aberturas.stream().mapToLong(a -> a.quantidade() == null ? 0 : a.quantidade()).sum()
            <= 100;
  }

  public List<AberturaRequest> aberturasNormalizadas() {
    if (aberturas == null) {
      return List.of();
    }

    return aberturas;
  }
}
