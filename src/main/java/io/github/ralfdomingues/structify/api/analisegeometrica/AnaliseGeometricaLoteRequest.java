package io.github.ralfdomingues.structify.api.analisegeometrica;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Lote limitado para agrupar paredes e validações auxiliares de apoios. */
public record AnaliseGeometricaLoteRequest(
    @NotEmpty(message = "o lote precisa conter ao menos uma análise")
        @Size(max = 500, message = "o lote não pode exceder 500 análises")
        List<@NotNull @Valid AnaliseGeometricaRequest> analises) {}
