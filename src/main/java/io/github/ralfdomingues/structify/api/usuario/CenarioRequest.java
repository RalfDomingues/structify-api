package io.github.ralfdomingues.structify.api.usuario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CenarioRequest(@NotBlank @Size(max = 100) String nome) {}
