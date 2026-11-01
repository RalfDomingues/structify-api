package io.github.ralfdomingues.structify.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.ralfdomingues.structify.e2e.factory.DadosTesteApi;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

/** Medição opt-in com H2 descartável. Nunca executa por padrão na suíte normal. */
@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfSystemProperty(named = "structify.benchmark", matches = "true")
class SegurancaDesempenhoTest {
  private static final int AQUECIMENTO = 20;
  private static final int AMOSTRAS = 100;
  private static final String SENHA = "senha-sintetica-123";

  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;
  @Autowired JdbcTemplate banco;

  @Test
  void medeFluxosLegitimosSemLimitesDeAtaque() throws Exception {
    String email = "benchmark-" + UUID.randomUUID() + "@exemplo.test";
    var cadastro =
        mvc.perform(
                post("/api/autenticacao/cadastro")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        json.writeValueAsBytes(
                            Map.of("nome", "Conta sintética", "email", email, "senha", SENHA))))
            .andReturn();
    assertThat(cadastro.getResponse().getStatus()).isEqualTo(201);
    UUID contaId =
        UUID.fromString(
            json.readTree(cadastro.getResponse().getContentAsString()).path("id").asText());
    MockHttpSession sessao = (MockHttpSession) cadastro.getRequest().getSession(false);
    byte[] parede = json.writeValueAsBytes(DadosTesteApi.parede());
    byte[] login = json.writeValueAsBytes(Map.of("email", email, "senha", SENHA));

    try {
      Map<String, Object> relatorio = new LinkedHashMap<>();
      relatorio.put("executadoEm", Instant.now().toString());
      relatorio.put("commit", System.getProperty("structify.commit", "informar-no-comando"));
      relatorio.put("ambiente", "MockMvc + H2 em memória; sem rede, proxy ou navegador");
      relatorio.put("java", System.getProperty("java.version"));
      relatorio.put("aquecimentoPorFluxo", AQUECIMENTO);
      relatorio.put("amostrasPorFluxo", AMOSTRAS);
      relatorio.put("heapUsadoAntesBytes", heapUsado());
      relatorio.put(
          "analiseParede",
          medir(
              () -> {
                int status =
                    mvc.perform(
                            post("/api/analises-geometricas")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(parede))
                        .andReturn()
                        .getResponse()
                        .getStatus();
                assertThat(status).isEqualTo(200);
              }));
      relatorio.put(
          "listarProjetos",
          medir(
              () -> {
                int status =
                    mvc.perform(get("/api/projetos").session(sessao))
                        .andReturn()
                        .getResponse()
                        .getStatus();
                assertThat(status).isEqualTo(200);
              }));
      relatorio.put(
          "loginCorreto",
          medir(
              () -> {
                int status =
                    mvc.perform(
                            post("/api/autenticacao/login")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(login))
                        .andReturn()
                        .getResponse()
                        .getStatus();
                assertThat(status).isEqualTo(200);
              }));
      relatorio.put("heapUsadoDepoisBytes", heapUsado());
      Path destino = Path.of("target", "seguranca-desempenho.json");
      Files.createDirectories(destino.getParent());
      json.writerWithDefaultPrettyPrinter().writeValue(destino.toFile(), relatorio);
      System.out.println("Linha de base de segurança: " + destino.toAbsolutePath());
    } finally {
      banco.update("delete from contas where usuario_id = ?", contaId);
      banco.update("delete from usuarios where id = ?", contaId);
    }
  }

  private Map<String, Number> medir(Operacao operacao) throws Exception {
    for (int i = 0; i < AQUECIMENTO; i++) operacao.executar();
    List<Long> nanos = new ArrayList<>(AMOSTRAS);
    for (int i = 0; i < AMOSTRAS; i++) {
      long inicio = System.nanoTime();
      operacao.executar();
      nanos.add(System.nanoTime() - inicio);
    }
    Collections.sort(nanos);
    Map<String, Number> resultado = new LinkedHashMap<>();
    resultado.put("p50Ms", nanos.get((AMOSTRAS - 1) / 2) / 1_000_000.0);
    resultado.put("p95Ms", nanos.get((int) Math.ceil(AMOSTRAS * 0.95) - 1) / 1_000_000.0);
    resultado.put("maxMs", nanos.getLast() / 1_000_000.0);
    resultado.put(
        "mediaMs", nanos.stream().mapToLong(Long::longValue).average().orElse(0) / 1_000_000.0);
    return resultado;
  }

  private long heapUsado() {
    Runtime runtime = Runtime.getRuntime();
    return runtime.totalMemory() - runtime.freeMemory();
  }

  @FunctionalInterface
  private interface Operacao {
    void executar() throws Exception;
  }
}
