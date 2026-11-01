package io.github.ralfdomingues.structify.api.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.ralfdomingues.structify.service.analisegeometrica.AnaliseGeometricaService;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Garante que bitola, peso, limite e estrutura da Casa de Araucária variem juntos. */
class MatrizEspessurasMadeiraHttpTest {
  private final MockMvc api =
      MockMvcBuilders.standaloneSetup(
              new AnaliseGeometricaController(new AnaliseGeometricaService()))
          .build();
  private final ObjectMapper json = new ObjectMapper();

  @Test
  void deveManterTodaARespostaIgualComOuSemLarguraLegadaDoEsteio() throws Exception {
    String semLarguraLegada =
        resposta(
            """
			{"comprimento":8,"altura":2.8,"espessura":0.10,
			 "codigoMaterial":"TABUA_E_MATA_JUNTA","estruturaMadeira":{}}
			""");
    String larguraLegada =
        resposta(
            """
			{"comprimento":8,"altura":2.8,"espessura":0.10,
			 "codigoMaterial":"TABUA_E_MATA_JUNTA",
			 "estruturaMadeira":{"larguraPilar":0.25}}
			""");

    assertThat(json.readTree(larguraLegada))
        .as(
            "larguraPilar é legado: não pode alterar geometria, cargas, resistências ou quantitativos")
        .isEqualTo(json.readTree(semLarguraLegada));
  }

  @ParameterizedTest(name = "parede {0} m, tábua {1} m")
  @CsvSource({
    "0.10, 0.025, 0.19, 7.7041",
    "0.15, 0.0375, 0.22, 26.0012",
    "0.20, 0.050, 0.25, 61.6326"
  })
  void estruturaCompletaPermaneceCoerenteAoEngrossarAsTabuas(
      String espessura, String tabua, String larguraEsteio, String limiteEsperado)
      throws Exception {
    String corpo =
        """
			{"comprimento":8,"altura":2.8,"espessura":%s,"codigoMaterial":"TABUA_E_MATA_JUNTA",
			 "aberturas":[
			  {"tipo":"JANELA","largura":1.2,"altura":1.2,"quantidade":1,"centroHorizontal":1.775,"distanciaPiso":0.8},
			  {"tipo":"PORTA","largura":0.9,"altura":2.1,"quantidade":1,"centroHorizontal":4.85},
			  {"tipo":"JANELA","largura":1.2,"altura":1.2,"quantidade":1,"centroHorizontal":6.50,"distanciaPiso":0.8}],
			 "estruturaMadeira":{"larguraPilar":%s,"pisoSuperior":{"profundidade":3,"espessura":0.025,
			  "tipoUso":"RESIDENCIAL_GERAL"}}}
			"""
            .formatted(espessura, larguraEsteio);
    JsonNode analise =
        json.readTree(
            api.perform(
                    post("/api/analises-geometricas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8));
    assertThat(analise.path("avaliacaoConfiguracao").path("estado").asText())
        .as("%s: %s", espessura, analise.path("avaliacaoConfiguracao").path("impedimentos"))
        .isEqualTo("CONFIGURACAO_COERENTE");
    assertThat(analise.path("avaliacaoConfiguracao").path("impedimentos")).isEmpty();
    assertThat(analise.path("casaAraucaria").path("paineis")).hasSize(2);
    assertThat(analise.path("casaAraucaria").path("pisoSuperior").path("barrotes")).isNotEmpty();
    JsonNode limite = regra(analise, "RESISTENCIA_PAREDE_001");
    JsonNode carga = regra(analise, "CARGA_LINEAR_MADEIRA_001");
    assertThat(limite.path("memoriaCalculo").asText())
        .contains(
            "tábuas verticais de "
                + new BigDecimal(tabua)
                    .multiply(new BigDecimal("100"))
                    .stripTrailingZeros()
                    .toPlainString()
                + " cm");
    assertThat(limite.path("estadoVerificacaoEstrutural").asText()).isEqualTo("NAO_VERIFICADO");
    assertThat(limite.path("valor").decimalValue()).isEqualByComparingTo(limiteEsperado);
    assertThat(limite.path("valor").decimalValue())
        .isGreaterThan(carga.path("valor").decimalValue());
    JsonNode casa = analise.path("casaAraucaria");
    assertThat(casa.path("paineis").get(0).path("vedacao").path("cargaLinearMedia").decimalValue())
        .as("As aberturas distintas mudam a carga dos painéis, não o limite da faixa íntegra")
        .isNotEqualByComparingTo(
            casa.path("paineis").get(1).path("vedacao").path("cargaLinearMedia").decimalValue());
    for (JsonNode peca : casa.path("inventarioEstrutura").path("pecas"))
      if ("PILAR".equals(peca.path("tipo").asText()))
        assertThat(peca.path("larguraSecao").decimalValue())
            .as("A largura legada %s não governa a seção automática", larguraEsteio)
            .isEqualByComparingTo("0.10");
    for (String tipo : new String[] {"baldrames", "frechais"})
      for (JsonNode viga : casa.path("solicitacoes").path(tipo))
        assertThat(viga.path("resistenciaFlexao").path("limiteCargaEquivalenteKN").decimalValue())
            .isGreaterThanOrEqualTo(
                viga.path("resistenciaFlexao")
                    .path("cargaSolicitanteEquivalenteKN")
                    .decimalValue());
    for (JsonNode pilar : casa.path("solicitacoes").path("limitesCargaPilares"))
      assertThat(pilar.path("limiteResistenteKN").decimalValue())
          .isGreaterThanOrEqualTo(pilar.path("cargaSolicitanteKN").decimalValue());
    for (JsonNode barrote : casa.path("pisoSuperior").path("barrotes"))
      assertThat(
              barrote
                  .path("solicitacao")
                  .path("resistenciaFlexao")
                  .path("limiteCargaEquivalenteKN")
                  .decimalValue())
          .isGreaterThanOrEqualTo(
              barrote
                  .path("solicitacao")
                  .path("resistenciaFlexao")
                  .path("cargaSolicitanteEquivalenteKN")
                  .decimalValue());
  }

  private JsonNode regra(JsonNode analise, String codigo) {
    for (JsonNode regra : analise.path("resultadosRegrasTecnicas"))
      if (codigo.equals(regra.path("codigoRegra").asText())) return regra;
    throw new AssertionError("Regra ausente: " + codigo);
  }

  private String resposta(String corpo) throws Exception {
    return api.perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo))
        .andExpect(status().isOk())
        .andReturn()
        .getResponse()
        .getContentAsString(StandardCharsets.UTF_8);
  }
}
