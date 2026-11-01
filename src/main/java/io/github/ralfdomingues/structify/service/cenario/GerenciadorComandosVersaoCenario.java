package io.github.ralfdomingues.structify.service.cenario;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.ralfdomingues.structify.dominio.cenario.Cenario;
import io.github.ralfdomingues.structify.dominio.cenario.VersaoCenario;
import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Coordena comandos que alteram a versão atual de um cenário. */
final class GerenciadorComandosVersaoCenario {
  private final CenarioRepository cenarios;
  private final VersaoCenarioRepository versoes;
  private final LocalizadorAcessoCenario localizador;
  private final ValidadorSnapshotCenario validadorSnapshot;

  GerenciadorComandosVersaoCenario(
      CenarioRepository cenarios,
      VersaoCenarioRepository versoes,
      LocalizadorAcessoCenario localizador,
      ValidadorSnapshotCenario validadorSnapshot) {
    this.cenarios = cenarios;
    this.versoes = versoes;
    this.localizador = localizador;
    this.validadorSnapshot = validadorSnapshot;
  }

  VersaoCenario salvar(UUID usuarioId, UUID cenarioId, JsonNode snapshot, UUID versaoBaseId) {
    Usuario usuario = localizador.usuarioAtivo(usuarioId);
    validadorSnapshot.validar(snapshot);
    Cenario cenario = localizador.bloquearCenarioAtivo(usuarioId, cenarioId);
    UUID versaoAtualId = cenario.getVersaoAtual() == null ? null : cenario.getVersaoAtual().getId();
    if (!Objects.equals(versaoAtualId, versaoBaseId)) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "O projeto foi salvo em outra versão. Reabra o projeto antes de salvar novamente");
    }
    VersaoCenario versao =
        versoes.saveAndFlush(
            new VersaoCenario(
                cenario,
                cenario.getVersaoAtual(),
                usuario,
                snapshot.path("schemaVersion").intValue(),
                snapshot.deepCopy()));
    cenario.registrarVersao(versao);
    cenarios.saveAndFlush(cenario);
    return versao;
  }

  VersaoCenario selecionar(UUID usuarioId, UUID cenarioId, UUID versaoId) {
    Cenario cenario = localizador.bloquearCenarioAtivo(usuarioId, cenarioId);
    VersaoCenario versao =
        versoes
            .findById(versaoId)
            .filter(v -> v.getCenarioId().equals(cenarioId))
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Versão não encontrada"));
    cenario.registrarVersaoSelecionada(versao);
    return versao;
  }
}
