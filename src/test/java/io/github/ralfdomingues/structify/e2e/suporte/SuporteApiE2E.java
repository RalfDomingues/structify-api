package io.github.ralfdomingues.structify.e2e.suporte;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.ralfdomingues.structify.e2e.constantes.RotasApi;
import io.github.ralfdomingues.structify.e2e.factory.DadosTesteApi;
import io.github.ralfdomingues.structify.e2e.requisicoes.RequisicoesApi;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "structify.perfis-locais.enabled=true",
      "structify.cors.allowed-origins[0]=http://localhost:4200",
      "structify.cors.allowed-origins[1]=http://127.0.0.1:4200",
      "spring.http.client.factory=simple"
    })
@Import(ConfiguracaoServidorApiE2E.class)
public abstract class SuporteApiE2E {
  @Autowired private TestRestTemplate cliente;
  @Autowired private JdbcTemplate banco;
  protected RequisicoesApi api;
  private final List<UUID> usuariosCriados = new ArrayList<>();
  private final List<UUID> projetosCriados = new ArrayList<>();

  @BeforeEach
  void prepararCliente() {
    api = new RequisicoesApi(cliente);
  }

  protected UUID criarPerfil() {
    return criarPerfil("Perfil E2E " + UUID.randomUUID());
  }

  protected UUID criarPerfil(String nome) {
    ResponseEntity<JsonNode> resposta = api.criar(RotasApi.PERFIS, DadosTesteApi.nome(nome));
    assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    UUID id = idDaResposta(resposta);
    usuariosCriados.add(id);
    return id;
  }

  protected UUID criarProjeto(UUID usuarioId, String nome) {
    ResponseEntity<JsonNode> resposta =
        api.criar(RotasApi.projetos(usuarioId), DadosTesteApi.nome(nome));
    assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    UUID id = idDaResposta(resposta);
    projetosCriados.add(id);
    return id;
  }

  protected UUID idDaResposta(ResponseEntity<JsonNode> resposta) {
    assertThat(resposta.getBody()).isNotNull();
    return UUID.fromString(resposta.getBody().path("id").asText());
  }

  @AfterEach
  void removerDadosDeTeste() {
    for (UUID projetoId : projetosCriados) {
      banco.update("update cenarios set versao_atual_id = null where id = ?", projetoId);
      banco.update(
          "update versoes_cenario set versao_pai_id = null where cenario_id = ?", projetoId);
      banco.update("delete from versoes_cenario where cenario_id = ?", projetoId);
      banco.update("delete from cenarios where id = ?", projetoId);
    }
    for (UUID usuarioId : usuariosCriados)
      banco.update("delete from usuarios where id = ?", usuarioId);
  }
}
