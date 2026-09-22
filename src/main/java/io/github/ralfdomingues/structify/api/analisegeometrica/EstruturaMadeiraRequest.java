package io.github.ralfdomingues.structify.api.analisegeometrica;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

/** Presença explícita seleciona a estrutura de madeira, sem parâmetros de concreto. */
public record EstruturaMadeiraRequest(
	@NotNull(message = "largura do pilar de madeira é obrigatória")
	@Positive(message = "largura do pilar de madeira deve ser positiva")
	BigDecimal larguraPilar,
	boolean incluirEsteiosIntermediarios,
	@jakarta.validation.Valid PisoMadeiraRequest pisoSuperior
) { }
