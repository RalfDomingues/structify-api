package io.github.ralfdomingues.structify.api.pilar;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record PilarCompartilhadoLoteRequest(
    @NotEmpty(message = "o lote precisa conter ao menos um pilar")
        @Size(max = 500, message = "o lote não pode exceder 500 pilares")
        List<@NotNull @Valid PilarCompartilhadoRequest> analises) {}
