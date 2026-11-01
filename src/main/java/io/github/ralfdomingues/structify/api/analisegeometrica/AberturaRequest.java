package io.github.ralfdomingues.structify.api.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record AberturaRequest(
    @NotNull(message = "tipo da abertura é obrigatório") TipoAbertura tipo,
    @NotNull(message = "largura da abertura é obrigatória")
        @Positive(message = "largura da abertura deve ser maior que zero")
        BigDecimal largura,
    @NotNull(message = "altura da abertura é obrigatória")
        @Positive(message = "altura da abertura deve ser maior que zero")
        BigDecimal altura,
    @NotNull(message = "quantidade da abertura é obrigatória")
        @Min(value = 1, message = "quantidade da abertura deve ser maior que zero")
        @Max(value = 100, message = "quantidade da abertura não pode exceder 100")
        Integer quantidade,
    @Positive(message = "posição horizontal da abertura deve ser maior que zero")
        BigDecimal centroHorizontal,
    @jakarta.validation.constraints.PositiveOrZero(
            message = "distância da abertura ao piso não pode ser negativa")
        BigDecimal distanciaPiso) {

  public Abertura paraDominio() {
    return new Abertura(tipo, largura, altura, quantidade, centroHorizontal, distanciaPiso);
  }
}
