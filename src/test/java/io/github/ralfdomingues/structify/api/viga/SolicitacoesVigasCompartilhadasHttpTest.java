package io.github.ralfdomingues.structify.api.viga;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.ralfdomingues.structify.service.viga.SolicitacoesVigasCompartilhadasService;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SolicitacoesVigasCompartilhadasHttpTest {
	private final MockMvc api = MockMvcBuilders.standaloneSetup(
		new SolicitacoesVigasCompartilhadasController(new SolicitacoesVigasCompartilhadasService())).build();
	private final ObjectMapper json = new ObjectMapper();

	// Perfil conferido trecho a trecho pelo teste de reconstrução do snapshot V27 na interface.
	private static final String REQUISICAO_V27 = """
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
		String resposta = api.perform(post("/api/vigas-compartilhadas/solicitacoes")
			.contentType(MediaType.APPLICATION_JSON).content(REQUISICAO_V27))
			.andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
		JsonNode resistencia = json.readTree(resposta).path("tramos").get(0).path("resistenciaFlexao");

		BigDecimal momentoSolicitante = resistencia.path("momentoSolicitanteKNm").decimalValue();
		BigDecimal momentoResistente = resistencia.path("momentoResistenteKNm").decimalValue();
		assertThat(resistencia.path("versaoMetodo").asText()).isEqualTo("CA50_MD_DUAS_CAMADAS_1");
		assertThat(momentoSolicitante).isCloseTo(new BigDecimal("142.92"),
			org.assertj.core.data.Offset.offset(new BigDecimal("0.02")));
		assertThat(resistencia.path("secaoAtende").asBoolean()).isTrue();
		assertThat(momentoResistente).isGreaterThanOrEqualTo(momentoSolicitante);
		assertThat(momentoResistente).isCloseTo(new BigDecimal("155.49"),
			org.assertj.core.data.Offset.offset(new BigDecimal("0.02")));
		assertThat(resistencia.path("quantidadeBarras").asInt()).isEqualTo(6);
		assertThat(resistencia.path("diametroBarrasMm").decimalValue()).isEqualByComparingTo("12.5");
		assertThat(resistencia.path("camadas").asInt()).isLessThanOrEqualTo(2);
	}

	@Test
	void reprovaMesmaSolicitacaoDaV27QuandoASecaoFicaEstreita() throws Exception {
		String corpo = REQUISICAO_V27.replace("\"largura\":0.19", "\"largura\":0.12");
		String resposta = api.perform(post("/api/vigas-compartilhadas/solicitacoes")
			.contentType(MediaType.APPLICATION_JSON).content(corpo))
			.andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
		JsonNode resistencia = json.readTree(resposta).path("tramos").get(0).path("resistenciaFlexao");

		assertThat(resistencia.path("estado").asText()).isEqualTo("CALCULADO_COMPARAVEL");
		assertThat(resistencia.path("secaoAtende").asBoolean()).isFalse();
		assertThat(resistencia.path("momentoResistenteKNm").decimalValue())
			.isLessThan(resistencia.path("momentoSolicitanteKNm").decimalValue());
	}
}
