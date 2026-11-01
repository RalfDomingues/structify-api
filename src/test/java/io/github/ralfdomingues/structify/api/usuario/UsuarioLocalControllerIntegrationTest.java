package io.github.ralfdomingues.structify.api.usuario;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.ralfdomingues.structify.service.usuario.UsuarioRepository;
import io.github.ralfdomingues.structify.service.usuario.UsuarioService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "structify.perfis-locais.enabled=true")
@AutoConfigureMockMvc
class UsuarioLocalControllerIntegrationTest {
  @Autowired MockMvc mockMvc;
  @Autowired UsuarioRepository usuarios;
  @Autowired UsuarioService service;
  @Autowired ObjectMapper objectMapper;
  @Autowired JdbcTemplate jdbc;

  @Test
  void arquivaPerfilLogicamenteELiberaNomeParaNovoPerfil() throws Exception {
    String nome = "Perfil arquivado " + UUID.randomUUID();
    UUID usuarioId = service.criar(nome).getId();
    UUID substitutoId = null;
    try {
      mockMvc
          .perform(delete("/api/perfis-locais/{id}", usuarioId))
          .andExpect(status().isNoContent());
      org.assertj.core.api.Assertions.assertThat(
              jdbc.queryForObject(
                  "select arquivado from usuarios where id = ?", Boolean.class, usuarioId))
          .isTrue();
      mockMvc
          .perform(get("/api/perfis-locais"))
          .andExpect(status().isOk())
          .andExpect(
              org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                  .string(
                      org.hamcrest.Matchers.not(
                          org.hamcrest.Matchers.containsString(usuarioId.toString()))));

      String corpo = objectMapper.writeValueAsString(new UsuarioRequest(nome));
      String resposta =
          mockMvc
              .perform(
                  post("/api/perfis-locais").contentType(MediaType.APPLICATION_JSON).content(corpo))
              .andExpect(status().isCreated())
              .andReturn()
              .getResponse()
              .getContentAsString();
      substitutoId = UUID.fromString(objectMapper.readTree(resposta).path("id").asText());
      org.assertj.core.api.Assertions.assertThat(substitutoId).isNotEqualTo(usuarioId);
      org.assertj.core.api.Assertions.assertThat(
              jdbc.queryForObject(
                  "select count(*) from usuarios where nome = ?", Integer.class, nome))
          .isEqualTo(2);
    } finally {
      if (substitutoId != null) jdbc.update("delete from usuarios where id = ?", substitutoId);
      jdbc.update("delete from usuarios where id = ?", usuarioId);
    }
  }
}
