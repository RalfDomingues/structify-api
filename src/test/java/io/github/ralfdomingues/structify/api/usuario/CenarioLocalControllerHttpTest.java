package io.github.ralfdomingues.structify.api.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ralfdomingues.structify.api.error.GlobalExceptionHandler;
import io.github.ralfdomingues.structify.dominio.cenario.Cenario;
import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import io.github.ralfdomingues.structify.service.cenario.CenarioService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class CenarioLocalControllerHttpTest {
  @Test
  void aplicaLimiteDeCemCaracteresNaCriacaoERenomeacaoDeProjeto() throws Exception {
    var service = new CenarioServiceEmMemoria();
    MockMvc api =
        MockMvcBuilders.standaloneSetup(new CenarioLocalController(service, null))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    UUID usuarioId = UUID.randomUUID();
    UUID cenarioId = UUID.randomUUID();
    String nomeCem = "P".repeat(100);
    String nomeCentoEUma = "P".repeat(101);

    api.perform(
            post("/api/perfis-locais/{usuarioId}/projetos", usuarioId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(nomeCem)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.nome").value(nomeCem));
    api.perform(
            post("/api/perfis-locais/{usuarioId}/projetos", usuarioId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(nomeCentoEUma)))
        .andExpect(status().isBadRequest());
    assertThat(service.criacoes).isEqualTo(1);

    api.perform(
            put("/api/perfis-locais/{usuarioId}/projetos/{cenarioId}", usuarioId, cenarioId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(nomeCem)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.nome").value(nomeCem));
    api.perform(
            put("/api/perfis-locais/{usuarioId}/projetos/{cenarioId}", usuarioId, cenarioId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(nomeCentoEUma)))
        .andExpect(status().isBadRequest());
    assertThat(service.renomeacoes).isEqualTo(1);
  }

  @Test
  void rotaDeArquivamentoEncaminhaAmbosOsIdentificadoresEDevolveNoContent() throws Exception {
    var service = new CenarioServiceEmMemoria();
    MockMvc api =
        MockMvcBuilders.standaloneSetup(new CenarioLocalController(service, null))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    UUID usuarioId = UUID.randomUUID();
    UUID cenarioId = UUID.randomUUID();

    api.perform(
            post(
                "/api/perfis-locais/{usuarioId}/projetos/{cenarioId}/arquivar",
                usuarioId,
                cenarioId))
        .andExpect(status().isNoContent());

    assertThat(service.usuarioArquivado).isEqualTo(usuarioId);
    assertThat(service.cenarioArquivado).isEqualTo(cenarioId);
  }

  private static class CenarioServiceEmMemoria extends CenarioService {
    private UUID usuarioArquivado;
    private UUID cenarioArquivado;
    private int criacoes;
    private int renomeacoes;

    private CenarioServiceEmMemoria() {
      super(null, null);
    }

    @Override
    public Cenario criar(UUID usuarioId, String nome) {
      criacoes++;
      return new Cenario(new Usuario("Perfil de teste"), nome);
    }

    @Override
    public Cenario renomear(UUID usuarioId, UUID cenarioId, String nome) {
      renomeacoes++;
      return new Cenario(new Usuario("Perfil de teste"), nome);
    }

    @Override
    public void arquivar(UUID usuarioId, UUID cenarioId) {
      usuarioArquivado = usuarioId;
      cenarioArquivado = cenarioId;
    }
  }

  private static String json(String nome) {
    return "{\"nome\":\"" + nome + "\"}";
  }
}
