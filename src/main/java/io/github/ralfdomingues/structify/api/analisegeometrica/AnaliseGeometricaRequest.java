package io.github.ralfdomingues.structify.api.analisegeometrica;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record AnaliseGeometricaRequest(
	@NotNull(message = "comprimento e obrigatorio")
	@Positive(message = "comprimento deve ser maior que zero")
	BigDecimal comprimento,

	@NotNull(message = "altura e obrigatoria")
	@Positive(message = "altura deve ser maior que zero")
	BigDecimal altura,

	@NotNull(message = "espessura e obrigatoria")
	@Positive(message = "espessura deve ser maior que zero")
	BigDecimal espessura
) {
}
