package io.github.ralfdomingues.structify.api.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.ralfdomingues.structify.service.analisegeometrica.AnaliseGeometricaService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class FachadaExemploMateriaisHttpTest {
	private static final BigDecimal LITROS = new BigDecimal("1000");
	private static final BigDecimal COEFICIENTE_C25 = new BigDecimal("1.103");
	private final MockMvc api = MockMvcBuilders.standaloneSetup(
		new AnaliseGeometricaController(new AnaliseGeometricaService())).build();
	private final ObjectMapper json = new ObjectMapper();

	@Test
	void deveReconciliarCadaPecaEFazerSomatoriaIndependenteDaFachadaDeExemplo() throws Exception {
		String resposta = api.perform(post("/api/analises-geometricas")
			.contentType(MediaType.APPLICATION_JSON).content("""
				{
				  "comprimento": 8, "altura": 2.8, "espessura": 0.09,
				  "codigoMaterial": "BLOCO_CERAMICO",
				  "aberturas": [
				    {"tipo":"JANELA","largura":1.2,"altura":1.2,"quantidade":1,"centroHorizontal":1.775,"distanciaPiso":0.8},
				    {"tipo":"PORTA","largura":0.9,"altura":2.1,"quantidade":1,"centroHorizontal":4.697},
				    {"tipo":"JANELA","largura":1.2,"altura":1.2,"quantidade":1,"centroHorizontal":6.30,"distanciaPiso":0.8}
				  ],
				  "viga":{"largura":0.12,"fck":25,"cargaLajePorArea":4,"areaInfluenciaLaje":8,
				    "espessuraLaje":0.10,"tipoUsoLaje":"RESIDENCIAL_GERAL"},
				  "pilar":{"alturaLivre":2.8,"menorDimensao":0.19}
				}
				""")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString(StandardCharsets.UTF_8);
		JsonNode analise = json.readTree(resposta);
		JsonNode totais = analise.path("consolidacaoMateriais").path("totais");

		// Oráculo independente das composições SINAPI 87519, 105037 e 105040.
		BigDecimal areaAberturas = bd("0.9").multiply(bd("2.1"))
			.add(bd("1.2").multiply(bd("1.2")).multiply(bd("2")));
		BigDecimal areaLiquida = bd("8").multiply(bd("2.8")).subtract(areaAberturas);
		BigDecimal areaPecas = bd("0.10").multiply(bd("1.4").multiply(bd("2"))
			.add(bd("2.0").multiply(bd("2"))).add(bd("1.1")));
		BigDecimal areaBlocos = areaLiquida.subtract(areaPecas);
		assertThat(areaLiquida).isEqualByComparingTo("17.63");
		assertThat(areaBlocos).isEqualByComparingTo("16.84");
		conferirTotal(totais, "Blocos cerâmicos 9 x 19 x 19 cm", "un",
			areaBlocos.multiply(bd("28.31")).setScale(0, RoundingMode.CEILING));
		conferirTotal(totais, "Argamassa de assentamento 1:2:8", "L",
			areaBlocos.multiply(bd("0.0098")).setScale(4, RoundingMode.HALF_UP).multiply(LITROS));
		JsonNode pecas = conferirTotal(totais, "Peça pré-moldada de concreto armado", "L", bd("79"));
		JsonNode argamassaPecas = conferirTotal(totais, "Argamassa de assentamento de peças 1:2:9", "L", bd("10.27"));
		Map<String, BigDecimal> comprimentos = Map.of("Verga 1", bd("1.4"), "Contraverga 1", bd("2.0"),
			"Verga 2", bd("1.1"), "Verga 3", bd("1.4"), "Contraverga 3", bd("2.0"));
		assertThat(pecas.path("parcelas")).hasSize(comprimentos.size());
		assertThat(argamassaPecas.path("parcelas")).hasSize(comprimentos.size());
		Set<String> origensPecas = new HashSet<>();
		for (JsonNode parcela : pecas.path("parcelas")) {
			origensPecas.add(parcela.path("origem").asText());
			assertThat(valor(parcela, "quantidade"))
				.isEqualByComparingTo(comprimentos.get(parcela.path("origem").asText()).multiply(bd("0.010")).multiply(LITROS));
		}
		assertThat(origensPecas).containsExactlyInAnyOrderElementsOf(comprimentos.keySet());
		Set<String> origensArgamassa = new HashSet<>();
		for (JsonNode parcela : argamassaPecas.path("parcelas")) {
			origensArgamassa.add(parcela.path("origem").asText());
			assertThat(valor(parcela, "quantidade"))
				.isEqualByComparingTo(comprimentos.get(parcela.path("origem").asText()).multiply(bd("0.0013")).multiply(LITROS));
		}
		assertThat(origensArgamassa).containsExactlyInAnyOrderElementsOf(comprimentos.keySet());

		JsonNode concreto = material(totais, "Concreto usinado bombeável C25");
		Map<String, BigDecimal> esperadoPorPeca = new HashMap<>();
		for (JsonNode painel : analise.path("distribuicaoEstrutural").path("paineis")) {
			JsonNode viga = painel.path("resultadoViga");
			esperadoPorPeca.put("Viga " + painel.path("indice").asInt(),
				valor(viga, "vao").multiply(valor(viga, "largura")).multiply(valor(viga, "alturaAdotada"))
					.multiply(COEFICIENTE_C25).multiply(LITROS));
		}
		for (JsonNode pilar : analise.path("distribuicaoEstrutural").path("pilares")) {
			JsonNode dimensoes = pilar.path("resultadoPilar");
			esperadoPorPeca.put("Pilar " + pilar.path("indice").asInt(),
				valor(dimensoes, "areaAdotada").multiply(valor(dimensoes, "alturaLivre"))
					.multiply(COEFICIENTE_C25).multiply(LITROS));
		}
		esperadoPorPeca.put("Laje (faixa de influência)", bd("8").multiply(bd("0.10"))
			.multiply(COEFICIENTE_C25).multiply(LITROS));
		assertThat(esperadoPorPeca.get("Viga 1")).isEqualByComparingTo("211.776");
		assertThat(esperadoPorPeca.get("Viga 2")).isEqualByComparingTo("211.776");
		for (int indice = 1; indice <= 3; indice++)
			assertThat(esperadoPorPeca.get("Pilar " + indice)).isEqualByComparingTo("111.49124");
		assertThat(esperadoPorPeca.get("Laje (faixa de influência)")).isEqualByComparingTo("882.4");
		assertThat(concreto.path("parcelas")).hasSize(esperadoPorPeca.size());
		BigDecimal somaConferida = BigDecimal.ZERO;
		for (JsonNode parcela : concreto.path("parcelas")) {
			String origem = parcela.path("origem").asText();
			assertThat(esperadoPorPeca).containsKey(origem);
			assertThat(valor(parcela, "quantidade")).isEqualByComparingTo(esperadoPorPeca.get(origem));
			somaConferida = somaConferida.add(esperadoPorPeca.get(origem));
		}
		assertThat(valor(concreto, "quantidade")).isEqualByComparingTo(somaConferida);
		assertThat(somaConferida).isEqualByComparingTo("1640.42572");
	}

	private JsonNode conferirTotal(JsonNode totais, String nome, String unidade, BigDecimal esperado) {
		JsonNode material = material(totais, nome);
		assertThat(material.path("unidade").asText()).isEqualTo(unidade);
		assertThat(valor(material, "quantidade")).isEqualByComparingTo(esperado);
		BigDecimal soma = BigDecimal.ZERO;
		for (JsonNode parcela : material.path("parcelas")) soma = soma.add(valor(parcela, "quantidade"));
		assertThat(soma).isEqualByComparingTo(esperado);
		return material;
	}

	private JsonNode material(JsonNode totais, String nome) {
		for (JsonNode total : totais) if (nome.equals(total.path("material").asText())) return total;
		throw new AssertionError("Material ausente: " + nome);
	}

	private BigDecimal valor(JsonNode objeto, String campo) { return bd(objeto.path(campo).asText()); }
	private BigDecimal bd(String texto) { return new BigDecimal(texto); }
}
