package io.github.ralfdomingues.structify.api.usuario;

import io.github.ralfdomingues.structify.dominio.usuario.Conta;
import java.util.UUID;

public record ContaResponse(UUID id, String nome, String email) {
    public static ContaResponse de(Conta conta) {
        return new ContaResponse(conta.getUsuarioId(), conta.getNome(), conta.getEmail());
    }
}
