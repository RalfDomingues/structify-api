package io.github.ralfdomingues.structify.api.usuario;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ralfdomingues.structify.api.error.GlobalExceptionHandler;
import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import io.github.ralfdomingues.structify.service.usuario.UsuarioService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class UsuarioLocalControllerTest {
  private final ServicoPerfilEmMemoria service = new ServicoPerfilEmMemoria();
  private final MockMvc mockMvc =
      MockMvcBuilders.standaloneSetup(new UsuarioLocalController(service))
          .setControllerAdvice(new GlobalExceptionHandler())
          .build();

  @Test
  void listaPerfis() throws Exception {
    mockMvc
        .perform(get("/api/perfis-locais"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].nome").value("Ana"));
  }

  @Test
  void criaPerfilEValidaNome() throws Exception {
    mockMvc
        .perform(
            post("/api/perfis-locais")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Ana\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.nome").value("Ana"));
    mockMvc
        .perform(
            post("/api/perfis-locais")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"  \"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void aplicaLimiteDeOitentaCaracteresNaCriacaoERenomeacao() throws Exception {
    String oitenta = "A".repeat(80);
    String oitentaEUm = "A".repeat(81);
    mockMvc
        .perform(
            post("/api/perfis-locais")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(oitenta)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.nome").value(oitenta));
    mockMvc
        .perform(
            post("/api/perfis-locais")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(oitentaEUm)))
        .andExpect(status().isBadRequest());

    UUID id = UUID.randomUUID();
    mockMvc
        .perform(
            put("/api/perfis-locais/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(oitenta)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.nome").value(oitenta));
    mockMvc
        .perform(
            put("/api/perfis-locais/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(oitentaEUm)))
        .andExpect(status().isBadRequest());
  }

  @Test
  void arquivaPerfilPelaRotaHttpEDevolveNoContent() throws Exception {
    UUID id = UUID.randomUUID();
    mockMvc.perform(delete("/api/perfis-locais/{id}", id)).andExpect(status().isNoContent());
    org.assertj.core.api.Assertions.assertThat(service.idArquivado).isEqualTo(id);
  }

  private String json(String nome) {
    return "{\"nome\":\"" + nome + "\"}";
  }

  private static class ServicoPerfilEmMemoria extends UsuarioService {
    private UUID idArquivado;

    private ServicoPerfilEmMemoria() {
      super(null);
    }

    @Override
    public List<Usuario> listar() {
      return List.of(new Usuario("Ana"));
    }

    @Override
    public Usuario criar(String nome) {
      return new Usuario(nome);
    }

    @Override
    public Usuario renomear(UUID id, String nome) {
      return new Usuario(nome);
    }

    @Override
    public void arquivar(UUID id) {
      idArquivado = id;
    }
  }
}
