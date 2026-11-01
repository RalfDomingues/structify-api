package io.github.ralfdomingues.structify.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "structify.hosting.public=true")
@AutoConfigureMockMvc
@ActiveProfiles("prod")
class CalculoHospedagemPublicaTest {
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;

  @Test
  void bloqueiaCalculoSemContaNaHospedagemPublica() throws Exception {
    var resposta =
        mvc.perform(
                post("/api/analises-geometricas")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}"))
            .andReturn()
            .getResponse();

    assertThat(resposta.getStatus()).isEqualTo(401);
  }

  @Test
  void exigeCsrfNaMutacaoDeCalculoMesmoComConta() throws Exception {
    var sessao = criarSessao();
    var resposta =
        mvc.perform(
                post("/api/analises-geometricas")
                    .session(sessao.sessao())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}"))
            .andReturn()
            .getResponse();

    assertThat(resposta.getStatus()).isEqualTo(403);
  }

  @Test
  void contaAutenticadaComCsrfChegaAValidacaoDaAnalise() throws Exception {
    var sessao = criarSessao();
    var resposta =
        mvc.perform(
                post("/api/analises-geometricas")
                    .session(sessao.sessao())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}"))
            .andReturn()
            .getResponse();

    assertThat(resposta.getStatus()).isEqualTo(400);
  }

  private Sessao criarSessao() throws Exception {
    String email = "teste-" + UUID.randomUUID() + "@exemplo.test";
    var cadastro =
        mvc.perform(
                post("/api/autenticacao/cadastro")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        json.writeValueAsString(
                            Map.of("nome", "Teste", "email", email, "senha", "senha-segura-123"))))
            .andReturn();
    assertThat(cadastro.getResponse().getStatus()).isEqualTo(201);
    return new Sessao((MockHttpSession) cadastro.getRequest().getSession(false));
  }

  private record Sessao(MockHttpSession sessao) {}
}
