package io.github.ralfdomingues.structify.service.cenario;

import io.github.ralfdomingues.structify.dominio.cenario.Cenario;
import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import io.github.ralfdomingues.structify.service.usuario.UsuarioRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Centraliza a resolução de perfis e projetos ativos no escopo do usuário. */
final class LocalizadorAcessoCenario {
  private final CenarioRepository cenarios;
  private final UsuarioRepository usuarios;

  LocalizadorAcessoCenario(CenarioRepository cenarios, UsuarioRepository usuarios) {
    this.cenarios = cenarios;
    this.usuarios = usuarios;
  }

  Usuario usuarioAtivo(UUID usuarioId) {
    return usuarios
        .findByIdAndArquivadoFalse(usuarioId)
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil não encontrado"));
  }

  Cenario cenarioAtivo(UUID usuarioId, UUID cenarioId) {
    return cenarios
        .findByIdAndUsuario_IdAndArquivadoFalse(cenarioId, usuarioId)
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Projeto não encontrado"));
  }

  Cenario bloquearCenarioAtivo(UUID usuarioId, UUID cenarioId) {
    return cenarios
        .bloquearAtivoDoPerfil(usuarioId, cenarioId)
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Projeto não encontrado"));
  }
}
