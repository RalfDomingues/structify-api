package io.github.ralfdomingues.structify.api.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.ralfdomingues.structify.e2e.factory.DadosTesteApi;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class AutenticacaoControllerIntegracaoTest {
  private static final String ATRIBUTO_AUTENTICADO_EM = "structify.autenticado-em";
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;
  @Autowired JdbcTemplate banco;

  @Test
  void cadastroSessaoEIsolamentoPorProprietario() throws Exception {
    Sessao primeira = new Sessao();
    Sessao segunda = new Sessao();
    String emailA = "a-" + UUID.randomUUID() + "@exemplo.com";
    String emailB = "b-" + UUID.randomUUID() + "@exemplo.com";
    UUID idA =
        UUID.fromString(
            id(
                primeira.enviar(
                    "POST",
                    "/api/autenticacao/cadastro",
                    Map.of("nome", "Ana", "email", emailA, "senha", "senha-segura-123"))));
    UUID idB =
        UUID.fromString(
            id(
                segunda.enviar(
                    "POST",
                    "/api/autenticacao/cadastro",
                    Map.of("nome", "Bia", "email", emailB, "senha", "senha-segura-123"))));
    try {
      assertThat(
              banco.queryForObject(
                  "select senha_hash from contas where usuario_id = ?", String.class, idA))
          .startsWith("$2")
          .isNotEqualTo("senha-segura-123");
      assertThat(primeira.enviar("GET", "/api/autenticacao/sessao", null).getResponse().getStatus())
          .isEqualTo(200);
      String projeto = id(primeira.enviar("POST", "/api/projetos", Map.of("nome", "Privado")));
      id(
          primeira.enviar(
              "POST", "/api/projetos/" + projeto + "/versoes", DadosTesteApi.snapshot(4)));
      assertThat(segunda.enviar("GET", "/api/projetos", null).getResponse().getContentAsString())
          .doesNotContain(projeto);
      for (String rota :
          new String[] {
            "/api/projetos/" + projeto + "/versoes", "/api/projetos/" + projeto + "/versoes/atual"
          }) {
        assertThat(segunda.enviar("GET", rota, null).getResponse().getStatus()).isEqualTo(404);
      }
      assertThat(
              segunda
                  .enviar("PUT", "/api/projetos/" + projeto, Map.of("nome", "Roubado"))
                  .getResponse()
                  .getStatus())
          .isEqualTo(404);
      assertThat(
              segunda.enviar("DELETE", "/api/projetos/" + projeto, null).getResponse().getStatus())
          .isEqualTo(404);
      assertThat(
              segunda
                  .enviar(
                      "POST", "/api/projetos/" + projeto + "/versoes", DadosTesteApi.snapshot(5))
                  .getResponse()
                  .getStatus())
          .isEqualTo(404);
      assertThat(
              primeira
                  .enviar("GET", "/api/projetos/" + projeto + "/versoes/atual", null)
                  .getResponse()
                  .getStatus())
          .isEqualTo(200);
      assertThat(
              primeira
                  .enviar("POST", "/api/autenticacao/logout", Map.of())
                  .getResponse()
                  .getStatus())
          .isEqualTo(204);
      assertThat(primeira.enviar("GET", "/api/autenticacao/sessao", null).getResponse().getStatus())
          .isEqualTo(401);
    } finally {
      banco.update("update cenarios set versao_atual_id = null where usuario_id = ?", idA);
      banco.update("delete from versoes_cenario where autor_id = ?", idA);
      banco.update("delete from cenarios where usuario_id = ?", idA);
      for (UUID id : new UUID[] {idA, idB}) {
        banco.update("delete from contas where usuario_id = ?", id);
        banco.update("delete from usuarios where id = ?", id);
      }
    }
  }

  @Test
  void rejeitaCadastroInvalidoEAcessoAnonimo() throws Exception {
    assertThat(
            mvc.perform(
                    post("/api/autenticacao/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andReturn()
                .getResponse()
                .getStatus())
        .isEqualTo(403);
    var csrfResposta = mvc.perform(get("/api/autenticacao/csrf")).andReturn().getResponse();
    assertThat(csrfResposta.getStatus()).as(csrfResposta.getContentAsString()).isEqualTo(200);
    String token = json.readTree(csrfResposta.getContentAsString()).path("token").asText();
    assertThat(token).as(csrfResposta.getContentAsString()).isNotBlank();
    var cookie = csrfResposta.getCookie("XSRF-TOKEN");
    assertThat(cookie).as("Cabeçalhos CSRF: %s", csrfResposta.getHeaderNames()).isNotNull();
    assertThat(cookie.getValue()).isEqualTo(token);
    assertThat(cookie.isHttpOnly()).isTrue();
    assertThat(
            mvc.perform(
                    post("/api/autenticacao/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .cookie(cookie)
                        .header("X-XSRF-TOKEN", token))
                .andReturn()
                .getResponse()
                .getStatus())
        .isEqualTo(400);
    assertThat(
            mvc.perform(
                    post("/api/autenticacao/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .with(csrf()))
                .andReturn()
                .getResponse()
                .getStatus())
        .isEqualTo(400);
    assertThat(mvc.perform(get("/api/projetos")).andReturn().getResponse().getStatus())
        .isEqualTo(401);
    assertThat(mvc.perform(get("/api/health")).andReturn().getResponse().getStatus())
        .isEqualTo(200);
    assertThat(mvc.perform(get("/api/materiais")).andReturn().getResponse().getStatus())
        .isEqualTo(200);
    assertThat(
            mvc.perform(
                    post("/api/analises-geometricas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andReturn()
                .getResponse()
                .getStatus())
        .isEqualTo(400);
  }

  @Test
  void loginTrocaSenhaExpiracaoECors() throws Exception {
    Sessao navegador = new Sessao();
    String email = "conta-" + UUID.randomUUID() + "@exemplo.com";
    UUID id =
        UUID.fromString(
            id(
                navegador.enviar(
                    "POST",
                    "/api/autenticacao/cadastro",
                    Map.of("nome", "Ana", "email", email, "senha", "senha-segura-123"))));
    try {
      navegador.enviar("POST", "/api/autenticacao/logout", Map.of());
      assertThat(
              navegador
                  .enviar(
                      "POST",
                      "/api/autenticacao/login",
                      Map.of("email", email, "senha", "incorreta"))
                  .getResponse()
                  .getStatus())
          .isEqualTo(401);
      assertThat(
              navegador
                  .enviar(
                      "POST",
                      "/api/autenticacao/login",
                      Map.of("email", email.toUpperCase(), "senha", "senha-segura-123"))
                  .getResponse()
                  .getStatus())
          .isEqualTo(200);
      assertThat(
              navegador
                  .enviar(
                      "PUT",
                      "/api/autenticacao/senha",
                      Map.of("senhaAtual", "incorreta", "novaSenha", "nova-senha-segura-123"))
                  .getResponse()
                  .getStatus())
          .isEqualTo(400);
      assertThat(
              navegador
                  .enviar(
                      "PUT",
                      "/api/autenticacao/senha",
                      Map.of(
                          "senhaAtual", "senha-segura-123", "novaSenha", "nova-senha-segura-123"))
                  .getResponse()
                  .getStatus())
          .isEqualTo(204);
      navegador.enviar("POST", "/api/autenticacao/logout", Map.of());
      assertThat(
              navegador
                  .enviar(
                      "POST",
                      "/api/autenticacao/login",
                      Map.of("email", email, "senha", "senha-segura-123"))
                  .getResponse()
                  .getStatus())
          .isEqualTo(401);
      assertThat(
              navegador
                  .enviar(
                      "POST",
                      "/api/autenticacao/login",
                      Map.of("email", email, "senha", "nova-senha-segura-123"))
                  .getResponse()
                  .getStatus())
          .isEqualTo(200);
      navegador.sessao.clearAttributes();
      assertThat(
              navegador.enviar("GET", "/api/autenticacao/sessao", null).getResponse().getStatus())
          .isEqualTo(401);
      var permitida =
          mvc.perform(
                  options("/api/projetos")
                      .header("Origin", "http://localhost:4200")
                      .header("Access-Control-Request-Method", "POST")
                      .header("Access-Control-Request-Headers", "X-XSRF-TOKEN,Content-Type"))
              .andReturn()
              .getResponse();
      assertThat(permitida.getHeader("Access-Control-Allow-Credentials")).isEqualTo("true");
      assertThat(permitida.getHeader("Access-Control-Allow-Origin"))
          .isEqualTo("http://localhost:4200");
      var calculo =
          mvc.perform(
                  options("/api/analises-geometricas")
                      .header("Origin", "http://localhost:4200")
                      .header("Access-Control-Request-Method", "POST"))
              .andReturn()
              .getResponse();
      assertThat(calculo.getHeader("Access-Control-Allow-Credentials")).isNotEqualTo("true");
      var proibida =
          mvc.perform(
                  options("/api/projetos")
                      .header("Origin", "https://origem-invalida.example")
                      .header("Access-Control-Request-Method", "POST"))
              .andReturn()
              .getResponse();
      assertThat(proibida.getHeader("Access-Control-Allow-Origin")).isNull();
    } finally {
      banco.update("delete from contas where usuario_id = ?", id);
      banco.update("delete from usuarios where id = ?", id);
    }
  }

  @Test
  void trocaDeSenhaRevogaOutrasSessoesDaConta() throws Exception {
    Sessao primeira = new Sessao();
    Sessao segunda = new Sessao();
    String email = "revogacao-" + UUID.randomUUID() + "@exemplo.test";
    UUID id =
        UUID.fromString(
            id(
                primeira.enviar(
                    "POST",
                    "/api/autenticacao/cadastro",
                    Map.of(
                        "nome", "Conta de teste", "email", email, "senha", "senha-ficticia-123"))));
    try {
      assertThat(
              segunda
                  .enviar(
                      "POST",
                      "/api/autenticacao/login",
                      Map.of("email", email, "senha", "senha-ficticia-123"))
                  .getResponse()
                  .getStatus())
          .isEqualTo(200);
      assertThat(
              primeira
                  .enviar(
                      "PUT",
                      "/api/autenticacao/senha",
                      Map.of(
                          "senhaAtual", "senha-ficticia-123", "novaSenha", "nova-ficticia-12345"))
                  .getResponse()
                  .getStatus())
          .isEqualTo(204);
      assertThat(segunda.enviar("GET", "/api/projetos", null).getResponse().getStatus())
          .isEqualTo(401);
    } finally {
      banco.update("delete from contas where usuario_id = ?", id);
      banco.update("delete from usuarios where id = ?", id);
    }
  }

  @Test
  void sessaoExpiraNoPrazoAbsolutoMesmoComAtividade() throws Exception {
    Sessao navegador = new Sessao();
    String email = "expiracao-" + UUID.randomUUID() + "@exemplo.test";
    UUID id =
        UUID.fromString(
            id(
                navegador.enviar(
                    "POST",
                    "/api/autenticacao/cadastro",
                    Map.of(
                        "nome", "Conta de teste", "email", email, "senha", "senha-ficticia-123"))));
    try {
      navegador.sessao.setAttribute(
          ATRIBUTO_AUTENTICADO_EM, Instant.now().minusSeconds(13 * 60 * 60));
      assertThat(navegador.enviar("GET", "/api/projetos", null).getResponse().getStatus())
          .isEqualTo(401);
    } finally {
      banco.update("delete from contas where usuario_id = ?", id);
      banco.update("delete from usuarios where id = ?", id);
    }
  }

  @Test
  void limitaTentativasDaSenhaAtualSemAlterarSenhaOriginal() throws Exception {
    Sessao navegador = new Sessao();
    String email = "troca-limite-" + UUID.randomUUID() + "@exemplo.test";
    UUID id =
        UUID.fromString(
            id(
                navegador.enviar(
                    "POST",
                    "/api/autenticacao/cadastro",
                    Map.of(
                        "nome", "Conta de teste", "email", email, "senha", "senha-ficticia-123"))));
    try {
      for (int tentativa = 1; tentativa <= 3; tentativa++) {
        assertThat(
                navegador
                    .enviar(
                        "PUT",
                        "/api/autenticacao/senha",
                        Map.of(
                            "senhaAtual",
                            "incorreta-" + tentativa,
                            "novaSenha",
                            "nova-ficticia-12345"))
                    .getResponse()
                    .getStatus())
            .isEqualTo(400);
      }
      var bloqueada =
          navegador
              .enviar(
                  "PUT",
                  "/api/autenticacao/senha",
                  Map.of("senhaAtual", "incorreta-4", "novaSenha", "nova-ficticia-12345"))
              .getResponse();
      assertThat(bloqueada.getStatus()).isEqualTo(429);
      assertThat(bloqueada.getHeader("Retry-After")).isNotBlank();
      assertThat(
              navegador
                  .enviar("POST", "/api/autenticacao/logout", Map.of())
                  .getResponse()
                  .getStatus())
          .isEqualTo(204);
      assertThat(
              navegador
                  .enviar(
                      "POST",
                      "/api/autenticacao/login",
                      Map.of("email", email, "senha", "senha-ficticia-123"))
                  .getResponse()
                  .getStatus())
          .isEqualTo(200);
    } finally {
      banco.update("delete from contas where usuario_id = ?", id);
      banco.update("delete from usuarios where id = ?", id);
    }
  }

  @Test
  void limitaTentativasRepetidasDeLoginComRetryAfter() throws Exception {
    Sessao navegador = new Sessao();
    String email = "limite-" + UUID.randomUUID() + "@exemplo.com";
    UUID id =
        UUID.fromString(
            id(
                navegador.enviar(
                    "POST",
                    "/api/autenticacao/cadastro",
                    Map.of("nome", "Ana", "email", email, "senha", "senha-segura-123"))));
    try {
      navegador.enviar("POST", "/api/autenticacao/logout", Map.of());
      for (int tentativa = 0; tentativa < 3; tentativa++) {
        assertThat(
                navegador
                    .enviar(
                        "POST",
                        "/api/autenticacao/login",
                        Map.of("email", email, "senha", "incorreta"))
                    .getResponse()
                    .getStatus())
            .as("Falha %s ainda recebe resposta genérica de credenciais", tentativa + 1)
            .isEqualTo(401);
      }

      var bloqueada =
          navegador
              .enviar(
                  "POST",
                  "/api/autenticacao/login",
                  Map.of("email", email.toUpperCase(), "senha", "senha-segura-123"))
              .getResponse();
      assertThat(bloqueada.getStatus()).isEqualTo(429);
      assertThat(bloqueada.getHeader("Retry-After")).isEqualTo("600");
    } finally {
      banco.update("delete from contas where usuario_id = ?", id);
      banco.update("delete from usuarios where id = ?", id);
    }
  }

  @Test
  void rejeitaCredenciaisDeLoginAcimaDosLimitesAntesDeAutenticar() throws Exception {
    var emailGrande =
        mvc.perform(
                post("/api/autenticacao/login")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        json.writeValueAsBytes(
                            Map.of("email", "a".repeat(255), "senha", "senha-segura-123"))))
            .andReturn()
            .getResponse();
    var senhaGrande =
        mvc.perform(
                post("/api/autenticacao/login")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        json.writeValueAsBytes(
                            Map.of("email", "a@exemplo.com", "senha", "x".repeat(129)))))
            .andReturn()
            .getResponse();

    assertThat(emailGrande.getStatus()).isEqualTo(400);
    assertThat(senhaGrande.getStatus()).isEqualTo(400);
  }

  @Test
  void validaLimiteEmBytesDoBcryptNoCadastroTrocaESenhaDeLogin() throws Exception {
    String email = "bytes-" + UUID.randomUUID() + "@exemplo.com";
    String senhaMultibyteLonga = "é".repeat(37);
    var cadastro =
        mvc.perform(
                post("/api/autenticacao/cadastro")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        json.writeValueAsBytes(
                            Map.of("nome", "Ana", "email", email, "senha", senhaMultibyteLonga))))
            .andReturn()
            .getResponse();
    assertThat(cadastro.getStatus()).isEqualTo(400);

    UUID id =
        UUID.fromString(
            id(
                mvc.perform(
                        post("/api/autenticacao/cadastro")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(
                                json.writeValueAsBytes(
                                    Map.of(
                                        "nome",
                                        "Ana",
                                        "email",
                                        email,
                                        "senha",
                                        "senha-segura-123"))))
                    .andReturn()));
    try {
      var login =
          mvc.perform(
                  post("/api/autenticacao/login")
                      .with(csrf())
                      .contentType(MediaType.APPLICATION_JSON)
                      .content(
                          json.writeValueAsBytes(
                              Map.of("email", email, "senha", senhaMultibyteLonga))))
              .andReturn()
              .getResponse();
      assertThat(login.getStatus()).isEqualTo(401);

      Sessao sessao = new Sessao();
      assertThat(
              sessao
                  .enviar(
                      "POST",
                      "/api/autenticacao/login",
                      Map.of("email", email, "senha", "senha-segura-123"))
                  .getResponse()
                  .getStatus())
          .isEqualTo(200);
      var troca =
          sessao
              .enviar(
                  "PUT",
                  "/api/autenticacao/senha",
                  Map.of("senhaAtual", "senha-segura-123", "novaSenha", senhaMultibyteLonga))
              .getResponse();
      assertThat(troca.getStatus()).isEqualTo(400);
    } finally {
      banco.update("delete from contas where usuario_id = ?", id);
      banco.update("delete from usuarios where id = ?", id);
    }
  }

  private String id(MvcResult resultado) throws Exception {
    assertThat(resultado.getResponse().getStatus()).isBetween(200, 299);
    JsonNode corpo = json.readTree(resultado.getResponse().getContentAsString());
    return corpo.path("id").asText();
  }

  private final class Sessao {
    MockHttpSession sessao;

    MvcResult enviar(String metodo, String rota, Object corpo) throws Exception {
      MockHttpServletRequestBuilder request =
          switch (metodo) {
            case "POST" -> post(rota);
            case "PUT" -> put(rota);
            case "DELETE" -> delete(rota);
            default -> get(rota);
          };
      if (sessao != null) request.session(sessao);
      if (corpo != null)
        request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(corpo));
      if (!metodo.equals("GET")) request.with(csrf());
      MvcResult resultado = mvc.perform(request).andReturn();
      if (resultado.getRequest().getSession(false) instanceof MockHttpSession atual) sessao = atual;
      return resultado;
    }
  }
}
