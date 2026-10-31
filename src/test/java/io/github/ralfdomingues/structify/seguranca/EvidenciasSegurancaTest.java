package io.github.ralfdomingues.structify.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.ralfdomingues.structify.api.analisegeometrica.AberturaRequest;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.e2e.factory.DadosTesteApi;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Fotografias comportamentais de riscos; opt-in, H2 e identidades fictícias. */
@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfSystemProperty(named = "structify.provas", matches = "true")
class EvidenciasSegurancaTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate banco;
    @Autowired Validator validador;

    @Test
    void observaSemPayloadsDestrutivos() throws Exception {
        String email = "prova-" + UUID.randomUUID() + "@exemplo.test";
        String senha = "senha-ficticia-123";
        var cadastroPayload = Map.of("nome", "Conta fictícia", "email", email, "senha", senha);
        MvcResult cadastro = enviar(post("/api/autenticacao/cadastro"), null, cadastroPayload);
        assertThat(cadastro.getResponse().getStatus()).isEqualTo(201);
        UUID contaId = UUID.fromString(json.readTree(cadastro.getResponse().getContentAsString()).path("id").asText());
        MockHttpSession sessaoA = (MockHttpSession) cadastro.getRequest().getSession(false);
        UUID projetoId = null;
        Map<String, Object> observacoes = new LinkedHashMap<>();
        observacoes.put("ambiente", "MockMvc + H2 descartável; contas e conteúdo fictícios");
        observacoes.put("commit", System.getProperty("structify.commit", "informar-no-comando"));
        try {
            byte[] corpoComEspacos = (json.writeValueAsString(DadosTesteApi.parede())
                + " ".repeat(1_050_000)).getBytes(java.nio.charset.StandardCharsets.UTF_8);
            MvcResult corpoGrande = mvc.perform(post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON).content(corpoComEspacos)).andReturn();
            observacoes.put("item1CorpoBytes", corpoComEspacos.length);
            observacoes.put("item1CorpoStatus", corpoGrande.getResponse().getStatus());
            var abertura = new AberturaRequest(TipoAbertura.PORTA, BigDecimal.ONE,
                BigDecimal.ONE, 1_000_000, null, BigDecimal.ZERO);
            observacoes.put("item5QuantidadeUmMilhaoTemViolacao", !validador.validate(abertura).isEmpty());

            MvcResult repetido = enviar(post("/api/autenticacao/cadastro"), null, cadastroPayload);
            observacoes.put("item11CadastroRepetidoStatus", repetido.getResponse().getStatus());

            MvcResult loginB = enviar(post("/api/autenticacao/login"), null,
                Map.of("email", email, "senha", senha));
            assertThat(loginB.getResponse().getStatus()).isEqualTo(200);
            MockHttpSession sessaoB = (MockHttpSession) loginB.getRequest().getSession(false);

            MvcResult projeto = enviar(post("/api/projetos"), sessaoA, Map.of("nome", "Projeto fictício"));
            assertThat(projeto.getResponse().getStatus()).isEqualTo(201);
            projetoId = UUID.fromString(json.readTree(projeto.getResponse().getContentAsString()).path("id").asText());
            MvcResult versao = enviar(post("/api/projetos/" + projetoId + "/versoes"), sessaoA,
                DadosTesteApi.snapshot(4));
            assertThat(versao.getResponse().getStatus()).isEqualTo(201);
            MvcResult historico = mvc.perform(get("/api/projetos/" + projetoId + "/versoes")
                .session(sessaoA)).andReturn();
            assertThat(historico.getResponse().getStatus()).isEqualTo(200);
            observacoes.put("item8HistoricoIncluiSnapshot",
                historico.getResponse().getContentAsString().contains("\"snapshot\""));
            observacoes.put("item8HistoricoBytes", historico.getResponse().getContentAsByteArray().length);

            for (int tentativa = 1; tentativa <= 4; tentativa++) {
                MvcResult falha = enviar(put("/api/autenticacao/senha"), sessaoA,
                    Map.of("senhaAtual", "incorreta-" + tentativa, "novaSenha", "nova-senha-ficticia-123"));
                observacoes.put("item14Tentativa" + tentativa + "Status", falha.getResponse().getStatus());
            }

            MvcResult troca = enviar(put("/api/autenticacao/senha"), sessaoA,
                Map.of("senhaAtual", senha, "novaSenha", "nova-senha-ficticia-123"));
            // Quatro falhas anteriores devem bloquear também a tentativa correta.
            assertThat(troca.getResponse().getStatus()).isEqualTo(429);
            observacoes.put("item14SenhaCorretaDuranteBloqueioStatus", troca.getResponse().getStatus());
            MvcResult sessaoAntiga = mvc.perform(get("/api/projetos").session(sessaoB)).andReturn();
            observacoes.put("item7OutraSessaoDepoisDaTrocaStatus", sessaoAntiga.getResponse().getStatus());

            var parede = new LinkedHashMap<>(DadosTesteApi.parede());
            String marcador = "MATERIAL_FICTICIO_MARCADOR";
            parede.put("codigoMaterial", marcador);
            MvcResult material = enviar(post("/api/analises-geometricas"), null, parede);
            observacoes.put("item9Status", material.getResponse().getStatus());
            observacoes.put("item9RespostaRefleteMarcador",
                material.getResponse().getContentAsString().contains(marcador));

            Path destino = Path.of("target", "evidencias-seguranca.json");
            Files.createDirectories(destino.getParent());
            json.writerWithDefaultPrettyPrinter().writeValue(destino.toFile(), observacoes);
            System.out.println("Evidências de segurança: " + destino.toAbsolutePath());
        } finally {
            if (projetoId != null) {
                banco.update("update cenarios set versao_atual_id = null where id = ?", projetoId);
                banco.update("delete from versoes_cenario where cenario_id = ?", projetoId);
                banco.update("delete from cenarios where id = ?", projetoId);
            }
            banco.update("delete from contas where usuario_id = ?", contaId);
            banco.update("delete from usuarios where id = ?", contaId);
        }
    }

    private MvcResult enviar(MockHttpServletRequestBuilder requisicao, MockHttpSession sessao,
            Object conteudo) throws Exception {
        requisicao.with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(conteudo));
        if (sessao != null) requisicao.session(sessao);
        return mvc.perform(requisicao).andReturn();
    }
}
