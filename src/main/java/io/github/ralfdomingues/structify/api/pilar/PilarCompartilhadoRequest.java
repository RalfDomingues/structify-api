package io.github.ralfdomingues.structify.api.pilar;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;

public record PilarCompartilhadoRequest(
	@NotNull @Positive BigDecimal alturaLivre,
	@NotNull @Positive BigDecimal fck,
	@NotBlank @Pattern(regexp = "INTERMEDIARIO|EXTREMIDADE|CANTO") String posicao,
	@NotEmpty List<@NotNull @Valid AcaoPilarCompartilhadoRequest> acoes
) {
}
