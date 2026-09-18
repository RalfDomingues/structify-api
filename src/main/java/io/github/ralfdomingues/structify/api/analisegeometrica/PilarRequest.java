package io.github.ralfdomingues.structify.api.analisegeometrica;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record PilarRequest(
	@NotNull(message = "altura livre do pilar é obrigatória")
	@Positive(message = "altura livre do pilar deve ser maior que zero")
	BigDecimal alturaLivre,

	@NotBlank(message = "posição do pilar é obrigatória")
	String posicao,

	@DecimalMin(value = "0.14", message = "menor dimensão do pilar deve ser de pelo menos 0,14 m")
	BigDecimal menorDimensao
) {
}
