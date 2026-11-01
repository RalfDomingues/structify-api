package io.github.ralfdomingues.structify.api.usuario;

import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import java.time.Instant;
import java.util.UUID;

public record UsuarioResponse(UUID id, String nome, Instant criadoEm, Instant atualizadoEm) {
  public static UsuarioResponse de(Usuario usuario) {
    return new UsuarioResponse(
        usuario.getId(), usuario.getNome(), usuario.getCriadoEm(), usuario.getAtualizadoEm());
  }
}
