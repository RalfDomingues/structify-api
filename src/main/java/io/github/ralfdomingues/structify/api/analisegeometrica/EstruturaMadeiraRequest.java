package io.github.ralfdomingues.structify.api.analisegeometrica;

import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

/** Presença explícita seleciona a estrutura de madeira, sem parâmetros de concreto. */
public record EstruturaMadeiraRequest(
    /**
     * Campo legado opcional; quando informado deve ser positivo, mas não governa a seção
     * automática.
     */
    @Positive(message = "largura do pilar de madeira deve ser positiva") BigDecimal larguraPilar,
    @jakarta.validation.Valid PisoMadeiraRequest pisoSuperior,
    @jakarta.validation.constraints.DecimalMin("0.0") BigDecimal cargaPisoCompartilhadoPermanente,
    @jakarta.validation.constraints.DecimalMin("0.0") BigDecimal cargaPisoCompartilhadoVariavel) {}
