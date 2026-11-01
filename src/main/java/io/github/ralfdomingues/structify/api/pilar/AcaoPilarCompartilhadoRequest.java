package io.github.ralfdomingues.structify.api.pilar;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record AcaoPilarCompartilhadoRequest(
    @NotBlank String codigo,
    @NotBlank String descricao,
    @NotNull @PositiveOrZero BigDecimal valorCaracteristico,
    @Pattern(regexp = "PERMANENTE|VARIAVEL|NAO_INFORMADA") String natureza) {}
