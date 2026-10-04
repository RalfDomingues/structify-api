package io.github.ralfdomingues.structify.api.usuario;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record SalvarVersaoCenarioRequest(@NotNull JsonNode snapshot, UUID versaoBaseId) {}
