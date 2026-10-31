package io.github.ralfdomingues.structify.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

/** Pico local limitado a 30 sessões fictícias, sem rede nem dependências públicas. */
@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfSystemProperty(named = "structify.concorrencia", matches = "true")
class SegurancaConcorrenciaTest {
    private static final int SESSOES = 30;
    private static final String SENHA = "senha-sintetica-123";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate banco;

    @Test
    void medeTrintaSessoesAutenticadasSimultaneas() throws Exception {
        String email = "concorrencia-" + UUID.randomUUID() + "@exemplo.test";
        var cadastro = mvc.perform(post("/api/autenticacao/cadastro").with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(Map.of("nome", "Conta sintética", "email", email, "senha", SENHA))))
            .andReturn();
        assertThat(cadastro.getResponse().getStatus()).isEqualTo(201);
        UUID contaId = UUID.fromString(json.readTree(cadastro.getResponse().getContentAsString()).path("id").asText());
        List<MockHttpSession> sessoes = new ArrayList<>(SESSOES);
        try {
            for (int i = 0; i < SESSOES; i++) {
                var login = mvc.perform(post("/api/autenticacao/login").with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsBytes(Map.of("email", email, "senha", SENHA))))
                    .andReturn();
                assertThat(login.getResponse().getStatus()).isEqualTo(200);
                sessoes.add((MockHttpSession) login.getRequest().getSession(false));
            }

            var prontas = new CountDownLatch(SESSOES);
            var iniciar = new CountDownLatch(1);
            List<Long> nanos = Collections.synchronizedList(new ArrayList<>(SESSOES));
            List<Integer> status = Collections.synchronizedList(new ArrayList<>(SESSOES));
            long heapAntes = heapUsado();
            long inicioTotal = System.nanoTime();
            try (var pool = Executors.newFixedThreadPool(SESSOES)) {
                for (MockHttpSession sessao : sessoes) pool.submit(() -> {
                    prontas.countDown();
                    if (!iniciar.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("início expirou");
                    long inicio = System.nanoTime();
                    var resposta = mvc.perform(get("/api/projetos").session(sessao)).andReturn().getResponse();
                    nanos.add(System.nanoTime() - inicio);
                    status.add(resposta.getStatus());
                    return null;
                });
                assertThat(prontas.await(10, TimeUnit.SECONDS)).isTrue();
                iniciar.countDown();
            }
            long duracaoTotalMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicioTotal);
            assertThat(status).hasSize(SESSOES).containsOnly(200);
            Collections.sort(nanos);
            Map<String, Object> relatorio = new LinkedHashMap<>();
            relatorio.put("executadoEm", Instant.now().toString());
            relatorio.put("commit", System.getProperty("structify.commit", "informar-no-comando"));
            relatorio.put("ambiente", "MockMvc + H2; pico local, 30 sessões; sem rede/proxy/PostgreSQL");
            relatorio.put("sessoesConcorrentes", SESSOES);
            relatorio.put("requisicoesBemSucedidas", status.stream().filter(codigo -> codigo == 200).count());
            relatorio.put("duracaoTotalMs", duracaoTotalMs);
            relatorio.put("vazaoRequisicoesPorSegundo", SESSOES * 1000.0 / Math.max(1, duracaoTotalMs));
            relatorio.put("p50Ms", nanos.get((SESSOES - 1) / 2) / 1_000_000.0);
            relatorio.put("p95Ms", nanos.get((int) Math.ceil(SESSOES * 0.95) - 1) / 1_000_000.0);
            relatorio.put("heapUsadoAntesBytes", heapAntes);
            relatorio.put("heapUsadoDepoisBytes", heapUsado());
            Files.createDirectories(Path.of("target"));
            json.writerWithDefaultPrettyPrinter().writeValue(Path.of("target", "seguranca-concorrencia.json").toFile(), relatorio);
            System.out.println("Medição de concorrência: " + Path.of("target", "seguranca-concorrencia.json").toAbsolutePath());
        } finally {
            banco.update("delete from contas where usuario_id = ?", contaId);
            banco.update("delete from usuarios where id = ?", contaId);
        }
    }

    private long heapUsado() {
        Runtime runtime = Runtime.getRuntime();
        return runtime.totalMemory() - runtime.freeMemory();
    }
}
