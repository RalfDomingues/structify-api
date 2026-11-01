package io.github.ralfdomingues.structify.api.usuario;

import io.github.ralfdomingues.structify.dominio.cenario.Cenario;
import java.time.Instant;
import java.util.UUID;

public record CenarioResponse(
    UUID id,
    UUID usuarioId,
    String nome,
    boolean arquivado,
    Instant criadoEm,
    Instant atualizadoEm) {
  public static CenarioResponse de(Cenario cenario) {
    return new CenarioResponse(
        cenario.getId(),
        cenario.getUsuarioId(),
        cenario.getNome(),
        cenario.isArquivado(),
        cenario.getCriadoEm(),
        cenario.getAtualizadoEm());
  }
}
