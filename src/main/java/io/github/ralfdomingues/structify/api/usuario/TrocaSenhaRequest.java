package io.github.ralfdomingues.structify.api.usuario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TrocaSenhaRequest(
    @NotBlank String senhaAtual, @NotBlank @Size(min = 12, max = 72) String novaSenha) {}
