package io.github.ralfdomingues.structify.api.usuario;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import io.github.ralfdomingues.structify.e2e.factory.DadosTesteApi;
import io.github.ralfdomingues.structify.service.cenario.CenarioService;
import io.github.ralfdomingues.structify.service.cenario.VersaoCenarioService;
import io.github.ralfdomingues.structify.service.usuario.UsuarioRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "structify.perfis-locais.enabled=true")
@AutoConfigureMockMvc
class CenarioLocalControllerIntegrationTest {
  @Autowired MockMvc mockMvc;
  @Autowired UsuarioRepository usuarios;
  @Autowired CenarioService cenarios;
  @Autowired VersaoCenarioService versoes;
  @Autowired ObjectMapper objectMapper;
  @Autowired JdbcTemplate jdbc;

  @Test
  void arquivaProjetoComVersaoSalva() throws Exception {
    UUID usuarioId =
        usuarios.saveAndFlush(new Usuario("Perfil para exclusão " + UUID.randomUUID())).getId();
    String corpoCenario =
        objectMapper.writeValueAsString(new CenarioRequest("Projeto para exclusão"));
    String respostaCenario =
        mockMvc
            .perform(
                post("/api/perfis-locais/{usuarioId}/projetos", usuarioId)
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .content(corpoCenario))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    UUID cenarioId = UUID.fromString(objectMapper.readTree(respostaCenario).path("id").asText());
    UUID cenarioSubstitutoId = null;
    try {
      var snapshot = objectMapper.valueToTree(DadosTesteApi.snapshot(4).get("snapshot"));
      var requisicaoVersao = new SalvarVersaoCenarioRequest(snapshot, null);
      String respostaVersao =
          mockMvc
              .perform(
                  post(
                          "/api/perfis-locais/{usuarioId}/projetos/{cenarioId}/versoes",
                          usuarioId,
                          cenarioId)
                      .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                      .content(objectMapper.writeValueAsString(requisicaoVersao)))
              .andExpect(status().isCreated())
              .andReturn()
              .getResponse()
              .getContentAsString();
      UUID primeiraVersaoId =
          UUID.fromString(objectMapper.readTree(respostaVersao).path("id").asText());
      versoes.salvar(usuarioId, cenarioId, snapshot, primeiraVersaoId);
      mockMvc
          .perform(
              get(
                  "/api/perfis-locais/{usuarioId}/projetos/{cenarioId}/versoes/atual",
                  usuarioId,
                  cenarioId))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.cenarioId").value(cenarioId.toString()))
          .andExpect(jsonPath("$.numeroVersao").value(2))
          .andExpect(jsonPath("$.versaoPaiId").value(primeiraVersaoId.toString()));
      mockMvc
          .perform(
              delete("/api/perfis-locais/{usuarioId}/projetos/{cenarioId}", usuarioId, cenarioId))
          .andExpect(status().isNoContent());
      mockMvc
          .perform(
              get(
                  "/api/perfis-locais/{usuarioId}/projetos/{cenarioId}/versoes/atual",
                  usuarioId,
                  cenarioId))
          .andExpect(status().isNotFound());
      org.assertj.core.api.Assertions.assertThat(
              jdbc.queryForObject(
                  "select arquivado from cenarios where id = ?", Boolean.class, cenarioId))
          .isTrue();
      org.assertj.core.api.Assertions.assertThat(
              jdbc.queryForObject(
                  "select count(*) from versoes_cenario where cenario_id = ?",
                  Integer.class,
                  cenarioId))
          .isEqualTo(2);
      mockMvc
          .perform(get("/api/perfis-locais/{usuarioId}/projetos", usuarioId))
          .andExpect(status().isOk())
          .andExpect(
              org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                  .string(
                      org.hamcrest.Matchers.not(
                          org.hamcrest.Matchers.containsString(cenarioId.toString()))));
      cenarioSubstitutoId = cenarios.criar(usuarioId, "Projeto para exclusão").getId();
      org.assertj.core.api.Assertions.assertThat(cenarioSubstitutoId).isNotEqualTo(cenarioId);
      mockMvc
          .perform(get("/api/perfis-locais/{usuarioId}/projetos", usuarioId))
          .andExpect(status().isOk())
          .andExpect(
              org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                  .string(org.hamcrest.Matchers.containsString(cenarioSubstitutoId.toString())));
    } finally {
      jdbc.update("update cenarios set versao_atual_id = null where id = ?", cenarioId);
      jdbc.update(
          "update versoes_cenario set versao_pai_id = null where cenario_id = ?", cenarioId);
      jdbc.update("delete from versoes_cenario where cenario_id = ?", cenarioId);
      if (cenarioSubstitutoId != null)
        jdbc.update("delete from cenarios where id = ?", cenarioSubstitutoId);
      jdbc.update("delete from cenarios where id = ?", cenarioId);
      jdbc.update("delete from usuarios where id = ?", usuarioId);
    }
  }

  @Test
  void arquivaProjetoPelaRotaDoFrontendPreservandoHistoricoELiberandoNome() throws Exception {
    UUID usuarioId =
        usuarios.saveAndFlush(new Usuario("Perfil rota POST " + UUID.randomUUID())).getId();
    String nome = "Projeto rota POST";
    UUID cenarioId = cenarios.criar(usuarioId, nome).getId();
    UUID substitutoId = null;
    try {
      var snapshot = objectMapper.valueToTree(DadosTesteApi.snapshot(4).get("snapshot"));
      versoes.salvar(usuarioId, cenarioId, snapshot, null);
      mockMvc
          .perform(
              org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
                  "/api/perfis-locais/{usuarioId}/projetos/{cenarioId}/arquivar",
                  usuarioId,
                  cenarioId))
          .andExpect(status().isNoContent());
      org.assertj.core.api.Assertions.assertThat(
              jdbc.queryForObject(
                  "select arquivado from cenarios where id = ?", Boolean.class, cenarioId))
          .isTrue();
      org.assertj.core.api.Assertions.assertThat(
              jdbc.queryForObject(
                  "select count(*) from versoes_cenario where cenario_id = ?",
                  Integer.class,
                  cenarioId))
          .isEqualTo(1);
      mockMvc
          .perform(
              get(
                  "/api/perfis-locais/{usuarioId}/projetos/{cenarioId}/versoes",
                  usuarioId,
                  cenarioId))
          .andExpect(status().isNotFound());
      mockMvc
          .perform(get("/api/perfis-locais/{usuarioId}/projetos", usuarioId))
          .andExpect(status().isOk())
          .andExpect(
              org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                  .string(
                      org.hamcrest.Matchers.not(
                          org.hamcrest.Matchers.containsString(cenarioId.toString()))));
      substitutoId = cenarios.criar(usuarioId, nome).getId();
      org.assertj.core.api.Assertions.assertThat(substitutoId).isNotEqualTo(cenarioId);
    } finally {
      jdbc.update(
          "update cenarios set versao_atual_id = null where id in (?, ?)", cenarioId, substitutoId);
      jdbc.update(
          "update versoes_cenario set versao_pai_id = null where cenario_id = ?", cenarioId);
      jdbc.update("delete from versoes_cenario where cenario_id = ?", cenarioId);
      if (substitutoId != null) jdbc.update("delete from cenarios where id = ?", substitutoId);
      jdbc.update("delete from cenarios where id = ?", cenarioId);
      jdbc.update("delete from usuarios where id = ?", usuarioId);
    }
  }

  @Test
  void permiteExclusaoDeProjetoPeloNavegador() throws Exception {
    mockMvc
        .perform(
            options(
                    "/api/perfis-locais/{usuarioId}/projetos/{cenarioId}",
                    UUID.randomUUID(),
                    UUID.randomUUID())
                .header("Origin", "http://localhost:4200")
                .header("Access-Control-Request-Method", "DELETE"))
        .andExpect(status().isOk())
        .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"))
        .andExpect(
            header()
                .string(
                    "Access-Control-Allow-Methods",
                    org.hamcrest.Matchers.containsString("DELETE")));
  }
}
