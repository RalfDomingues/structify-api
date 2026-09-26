package io.github.ralfdomingues.structify.api.analisegeometrica;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;

public record PisoMadeiraRequest(
	@NotNull @Positive BigDecimal profundidade,
	@NotNull @Positive BigDecimal espessura,
	String tipoUso,
	@DecimalMin("0.0") BigDecimal sobrecargaPersonalizada
) { }
