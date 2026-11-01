package io.github.ralfdomingues.structify.api.usuario;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.ralfdomingues.structify.dominio.cenario.VersaoCenario;
import java.time.Instant;
import java.util.UUID;

public record VersaoCenarioResponse(
    UUID id,
    UUID cenarioId,
    long numeroVersao,
    UUID versaoPaiId,
    UUID autorId,
    int formatoVersao,
    JsonNode snapshot,
    Instant criadoEm) {
  public static VersaoCenarioResponse de(VersaoCenario versao) {
    return new VersaoCenarioResponse(
        versao.getId(),
        versao.getCenarioId(),
        versao.getNumeroVersao(),
        versao.getVersaoPaiId(),
        versao.getAutorId(),
        versao.getFormatoVersao(),
        versao.getSnapshot(),
        versao.getCriadoEm());
  }
}
