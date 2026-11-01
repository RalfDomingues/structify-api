package io.github.ralfdomingues.structify.api.viga;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.ralfdomingues.structify.api.error.GlobalExceptionHandler;
import io.github.ralfdomingues.structify.service.viga.SolicitacoesVigasCompartilhadasService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SolicitacoesVigasCompartilhadasHttpTest {
  private final MockMvc api =
      MockMvcBuilders.standaloneSetup(
              new SolicitacoesVigasCompartilhadasController(
                  new SolicitacoesVigasCompartilhadasService()))
          .setControllerAdvice(new GlobalExceptionHandler())
          .build();
  private final ObjectMapper json = new ObjectMapper();
  private static final String REQUISICAO_SIMPLES =
      """
		{"tramos":[{"identificador":"viga-1","comprimento":4,"largura":0.35,"altura":0.4,"fck":25,
		"trechos":[{"inicio":0,"fim":4,"permanenteInicio":1,"permanenteFim":1,"variavelInicio":0,"variavelFim":0}]}]}
		""";

  // Perfil conferido trecho a trecho pelo teste de reconstrução do snapshot V27 na interface.
  private static final String REQUISICAO_V27 =
      """
			{"tramos":[{"identificador":"viga-topo-2:vao-1","comprimento":6,
			 "largura":0.19,"altura":0.6,"fck":25,"trechos":[
			  {"inicio":0,"fim":1.7666869042689757,"permanenteInicio":2.85,
			   "permanenteFim":16.983495234151803,"variavelInicio":0,"variavelFim":5.300060712806927},
			  {"inicio":1.7666869042689757,"fim":2.2333130957310243,
			   "permanenteInicio":16.983495234151803,"permanenteFim":18.85,
			   "variavelInicio":5.300060712806927,"variavelFim":6},
			  {"inicio":2.2333130957310243,"fim":3.7666869042689757,
			   "permanenteInicio":18.85,"permanenteFim":18.85,
			   "variavelInicio":6,"variavelFim":6},
			  {"inicio":3.7666869042689757,"fim":4.233313095731024,
			   "permanenteInicio":18.85,"permanenteFim":16.983495234151807,
			   "variavelInicio":6,"variavelFim":5.3000607128069275},
			  {"inicio":4.233313095731024,"fim":6,
			   "permanenteInicio":16.983495234151807,"permanenteFim":2.85,
			   "variavelInicio":5.3000607128069275,"variavelFim":0}
			 ]}]}
			""";

  @Test
  void devolveArmaduraQueAtendeAoTramoCriticoGeradoPeloSnapshotV27() throws Exception {
    String resposta =
        api.perform(
                post("/api/vigas-compartilhadas/solicitacoes")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(REQUISICAO_V27))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);
    JsonNode resistencia = json.readTree(resposta).path("tramos").get(0).path("resistenciaFlexao");

    BigDecimal momentoSolicitante = resistencia.path("momentoSolicitanteKNm").decimalValue();
    BigDecimal momentoResistente = resistencia.path("momentoResistenteKNm").decimalValue();
    assertThat(resistencia.path("versaoMetodo").asText()).isEqualTo("CA50_MD_DUAS_CAMADAS_1");
    assertThat(momentoSolicitante.setScale(2, RoundingMode.HALF_UP)).isEqualByComparingTo("142.92");
    assertThat(resistencia.path("secaoAtende").asBoolean()).isTrue();
    assertThat(momentoResistente).isGreaterThanOrEqualTo(momentoSolicitante);
    assertThat(momentoResistente.setScale(2, RoundingMode.HALF_UP)).isEqualByComparingTo("155.49");
    assertThat(resistencia.path("quantidadeBarras").asInt()).isEqualTo(6);
    assertThat(resistencia.path("diametroBarrasMm").decimalValue()).isEqualByComparingTo("12.5");
    assertThat(resistencia.path("camadas").asInt()).isLessThanOrEqualTo(2);
  }

  @Test
  void reprovaMesmaSolicitacaoDaV27QuandoASecaoFicaEstreita() throws Exception {
    String corpo = REQUISICAO_V27.replace("\"largura\":0.19", "\"largura\":0.12");
    String resposta =
        api.perform(
                post("/api/vigas-compartilhadas/solicitacoes")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(corpo))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);
    JsonNode resistencia = json.readTree(resposta).path("tramos").get(0).path("resistenciaFlexao");

    assertThat(resistencia.path("estado").asText()).isEqualTo("CALCULADO_COMPARAVEL");
    assertThat(resistencia.path("secaoAtende").asBoolean()).isFalse();
    assertThat(resistencia.path("momentoResistenteKNm").decimalValue())
        .isLessThan(resistencia.path("momentoSolicitanteKNm").decimalValue());
  }

  @Test
  void rejeitaCamposInvalidosEmTodosOsNiveisDoRequestComErroEstruturado() throws Exception {
    assertRequestInvalido("{\"tramos\":[]}", "tramos");
    assertRequestInvalido(
        REQUISICAO_SIMPLES.replace("\"identificador\":\"viga-1\"", "\"identificador\":\" \""),
        "tramos[0].identificador");
    assertRequestInvalido(
        REQUISICAO_SIMPLES.replace("\"comprimento\":4", "\"comprimento\":0"),
        "tramos[0].comprimento");
    assertRequestInvalido(REQUISICAO_SIMPLES.replace("\"fck\":25", "\"fck\":19"), "tramos[0].fck");
    assertRequestInvalido(
        REQUISICAO_SIMPLES.replace(
            "\"trechos\":[{\"inicio\":0,\"fim\":4,\"permanenteInicio\":1,\"permanenteFim\":1,\"variavelInicio\":0,\"variavelFim\":0}]",
            "\"trechos\":[]"),
        "tramos[0].trechos");
    assertRequestInvalido(
        REQUISICAO_SIMPLES.replace("\"permanenteInicio\":1", "\"permanenteInicio\":-1"),
        "tramos[0].trechos[0].permanenteInicio");
  }

  private void assertRequestInvalido(String corpo, String campoEsperado) throws Exception {
    String resposta =
        api.perform(
                post("/api/vigas-compartilhadas/solicitacoes")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(corpo))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.erro").value("Bad Request"))
            .andExpect(jsonPath("$.mensagem").value("Validação falhou"))
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);
    var campos = json.readTree(resposta).path("campos");
    assertThat(campos)
        .anySatisfy(
            campo -> {
              assertThat(campo.path("campo").asText()).isEqualTo(campoEsperado);
              assertThat(campo.path("mensagem").asText()).isNotBlank();
            });
  }
}
