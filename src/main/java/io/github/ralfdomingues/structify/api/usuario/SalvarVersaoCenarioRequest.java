package io.github.ralfdomingues.structify.api.usuario;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;

public record SalvarVersaoCenarioRequest(@NotNull JsonNode snapshot) {}
