package io.github.ralfdomingues.structify.e2e.cenarios;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.ralfdomingues.structify.e2e.factory.DadosTesteApi;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "spring.http.client.factory=simple")
class AutenticacaoIsolamentoE2E {
  @LocalServerPort int porta;
  @Autowired ObjectMapper json;
  @Autowired JdbcTemplate banco;
  private UUID contaA;
  private UUID contaB;

  @AfterEach
  void limpar() {
    for (UUID id : new UUID[] {contaA, contaB}) {
      if (id == null) continue;
      banco.update("update cenarios set versao_atual_id = null where usuario_id = ?", id);
      banco.update("update versoes_cenario set versao_pai_id = null where autor_id = ?", id);
      banco.update("delete from versoes_cenario where autor_id = ?", id);
      banco.update("delete from cenarios where usuario_id = ?", id);
      banco.update("delete from contas where usuario_id = ?", id);
      banco.update("delete from usuarios where id = ?", id);
    }
  }

  @Test
  void impedeAcessoCruzadoEmTodasAsOperacoesPersistidas() throws Exception {
    Navegador primeiro = new Navegador();
    Navegador segundo = new Navegador();
    contaA = cadastrar(primeiro, "Ana", "ana-" + UUID.randomUUID() + "@exemplo.com");
    contaB = cadastrar(segundo, "Bia", "bia-" + UUID.randomUUID() + "@exemplo.com");

    String projetoA =
        id(primeiro.enviar("POST", "/api/projetos", Map.of("nome", "Projeto reservado")));
    String versaoA =
        id(
            primeiro.enviar(
                "POST", "/api/projetos/" + projetoA + "/versoes", DadosTesteApi.snapshot(4)));
    String projetoB =
        id(segundo.enviar("POST", "/api/projetos", Map.of("nome", "Projeto importado")));
    id(segundo.enviar("POST", "/api/projetos/" + projetoB + "/versoes", DadosTesteApi.snapshot(6)));
    assertThat(segundo.enviar("GET", "/api/projetos", null).corpo()).doesNotContain(projetoA);
    assertThat(primeiro.enviar("GET", "/api/projetos", null).corpo()).doesNotContain(projetoB);
    for (String rota :
        new String[] {
          "/api/projetos/" + projetoA + "/versoes", "/api/projetos/" + projetoA + "/versoes/atual"
        }) {
      assertThat(segundo.enviar("GET", rota, null).status()).isEqualTo(404);
    }
    assertThat(
            segundo.enviar("PUT", "/api/projetos/" + projetoA, Map.of("nome", "Invasão")).status())
        .isEqualTo(404);
    assertThat(segundo.enviar("DELETE", "/api/projetos/" + projetoA, null).status()).isEqualTo(404);
    assertThat(
            segundo
                .enviar("POST", "/api/projetos/" + projetoA + "/versoes", DadosTesteApi.snapshot(5))
                .status())
        .isEqualTo(404);
    assertThat(
            segundo
                .enviar(
                    "PUT", "/api/projetos/" + projetoA + "/versoes/" + versaoA + "/atual", Map.of())
                .status())
        .isEqualTo(404);
    assertThat(
            primeiro.enviar("GET", "/api/projetos/" + projetoA + "/versoes/atual", null).status())
        .isEqualTo(200);
    assertThat(
            primeiro.enviar("GET", "/api/projetos/" + projetoB + "/versoes/atual", null).status())
        .isEqualTo(404);
  }

  @Test
  void validaCadastroLoginHashSessaoLogoutCsrfEOrigem() throws Exception {
    Navegador navegador = new Navegador();
    Resposta cookieCsrf = navegador.enviarSemCsrf("GET", "/api/autenticacao/csrf", null);
    assertThat(cookieCsrf.status())
        .as("Resposta para obter cookie CSRF: %s", cookieCsrf.corpo())
        .isEqualTo(200);
    Resposta semCsrf =
        navegador.enviarSemCsrf(
            "POST",
            "/api/autenticacao/cadastro",
            Map.of("nome", "Ana", "email", "a@exemplo.com", "senha", "senha-segura-123"));
    assertThat(semCsrf.status()).as("Resposta sem CSRF: %s", semCsrf.corpo()).isEqualTo(403);
    assertThat(
            navegador
                .enviar(
                    "POST",
                    "/api/autenticacao/cadastro",
                    Map.of("nome", "", "email", "inválido", "senha", "curta"))
                .status())
        .isEqualTo(400);
    String email = "ana-" + UUID.randomUUID() + "@exemplo.com";
    contaA = cadastrar(navegador, "Ana", email);
    String hash =
        banco.queryForObject(
            "select senha_hash from contas where usuario_id = ?", String.class, contaA);
    assertThat(hash).startsWith("$2").isNotEqualTo("senha-segura-123");
    assertThat(navegador.enviar("GET", "/api/autenticacao/sessao", null).status()).isEqualTo(200);
    assertThat(navegador.enviar("POST", "/api/autenticacao/logout", Map.of()).status())
        .isEqualTo(204);
    assertThat(navegador.enviar("GET", "/api/autenticacao/sessao", null).status()).isEqualTo(401);
    assertThat(
            navegador
                .enviar(
                    "POST", "/api/autenticacao/login", Map.of("email", email, "senha", "errada"))
                .status())
        .isEqualTo(401);
    assertThat(
            navegador
                .enviar(
                    "POST",
                    "/api/autenticacao/login",
                    Map.of("email", email.toUpperCase(), "senha", "senha-segura-123"))
                .status())
        .isEqualTo(200);
    assertThat(navegador.enviar("GET", "/api/autenticacao/sessao", null).status()).isEqualTo(200);
    assertThat(new Navegador().enviar("GET", "/api/projetos", null).status()).isEqualTo(401);
    assertThat(
            navegador
                .preflight("http://localhost:4200")
                .cabecalho("access-control-allow-credentials"))
        .isEqualTo("true");
    assertThat(
            navegador
                .preflight("https://origem-invalida.example")
                .cabecalho("access-control-allow-origin"))
        .isNull();
  }

  private UUID cadastrar(Navegador navegador, String nome, String email) throws Exception {
    Resposta resposta =
        navegador.enviar(
            "POST",
            "/api/autenticacao/cadastro",
            Map.of("nome", nome, "email", email, "senha", "senha-segura-123"));
    assertThat(resposta.status())
        .as("Resposta de criação de conta: %s", resposta.corpo())
        .isEqualTo(201);
    return UUID.fromString(id(resposta));
  }

  private String id(Resposta resposta) throws Exception {
    assertThat(resposta.status()).isBetween(200, 299);
    return json.readTree(resposta.corpo()).path("id").asText();
  }

  private record Resposta(int status, String corpo, HttpResponse<String> original) {
    String cabecalho(String nome) {
      return original.headers().firstValue(nome).orElse(null);
    }
  }

  private final class Navegador {
    final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    final HttpClient cliente =
        HttpClient.newBuilder()
            .cookieHandler(cookies)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    String csrf;

    Resposta enviar(String metodo, String caminho, Object corpo) throws Exception {
      if (csrf == null && !metodo.equals("GET")) {
        Resposta resposta = enviarSemCsrf("GET", "/api/autenticacao/csrf", null);
        assertThat(resposta.status())
            .as("Resposta para obter CSRF: %s", resposta.corpo())
            .isEqualTo(200);
        csrf = json.readTree(resposta.corpo()).path("token").asText();
        assertThat(csrf).isNotBlank();
      }
      return requisitar(metodo, caminho, corpo, csrf);
    }

    Resposta enviarSemCsrf(String metodo, String caminho, Object corpo) throws Exception {
      return requisitar(metodo, caminho, corpo, null);
    }

    Resposta preflight(String origem) throws Exception {
      HttpRequest request =
          HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/api/projetos"))
              .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
              .header("Origin", origem)
              .header("Access-Control-Request-Method", "POST")
              .header("Access-Control-Request-Headers", "Content-Type,X-XSRF-TOKEN")
              .build();
      HttpResponse<String> response = cliente.send(request, HttpResponse.BodyHandlers.ofString());
      return new Resposta(response.statusCode(), response.body(), response);
    }

    private Resposta requisitar(String metodo, String caminho, Object corpo, String token)
        throws Exception {
      HttpRequest.Builder request =
          HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
              .method(
                  metodo,
                  corpo == null
                      ? HttpRequest.BodyPublishers.noBody()
                      : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(corpo)));
      if (corpo != null) request.header("Content-Type", "application/json");
      if (token != null && !metodo.equals("GET")) request.header("X-XSRF-TOKEN", token);
      HttpResponse<String> response =
          cliente.send(request.build(), HttpResponse.BodyHandlers.ofString());
      return new Resposta(response.statusCode(), response.body(), response);
    }
  }
}
