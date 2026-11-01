package io.github.ralfdomingues.structify.api.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.ralfdomingues.structify.api.error.GlobalExceptionHandler;
import io.github.ralfdomingues.structify.service.analisegeometrica.AnaliseGeometricaService;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

class MatrizCombinacoesEstruturaisHttpTest {

  private MockMvc mockMvc;

  @BeforeEach
  void configurarApiRealSemInfraestruturaExterna() {
    LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
    validator.afterPropertiesSet();
    mockMvc =
        MockMvcBuilders.standaloneSetup(
                new AnaliseGeometricaController(new AnaliseGeometricaService()))
            .setControllerAdvice(new GlobalExceptionHandler())
            .setValidator(validator)
            .build();
  }

  @Test
  void deveResponderParedeSemLajeVigaOuPilar() throws Exception {
    mockMvc
        .perform(requisicao(corpoSemElementos()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.distribuicaoEstrutural.quantidadePaineis").value(1))
        .andExpect(jsonPath("$.distribuicaoEstrutural.quantidadePilares").value(0))
        .andExpect(jsonPath("$.distribuicaoEstrutural.pilares", hasSize(0)))
        .andExpect(
            jsonPath(
                "$.avaliacaoConfiguracao.ressalvas",
                hasItems("A análise não inclui vigas e pilares pré-dimensionados.")));
  }

  @Test
  void deveAceitarApoiosIntermediariosExplicitosNoContratoHttp() throws Exception {
    mockMvc
        .perform(
            requisicao(
                """
			{"comprimento":6,"altura":2.8,"espessura":0.09,"codigoMaterial":"BLOCO_CERAMICO",
			 "aberturas":[],"viga":{"largura":0.3,"fck":25,"cargaLajePorArea":5,
			 "areaInfluenciaLaje":4.5,"vaoLaje":3,"espessuraLaje":0.15,"tipoUsoLaje":"RESIDENCIAL_GERAL"},
			 "pilar":{"alturaLivre":2.8,"menorDimensao":0.25},
			 "posicoesApoiosIntermediarios":[3]}
			"""))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.distribuicaoEstrutural.quantidadePaineis").value(2))
        .andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].comprimento").value(3.0))
        .andExpect(jsonPath("$.distribuicaoEstrutural.pilares", hasSize(3)));
  }

  @Test
  void deveRejeitarPilarSemLajeOuViga() throws Exception {
    mockMvc
        .perform(requisicao(corpo(false, false, true)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.mensagem").value("O pilar exige os dados completos da viga"));
  }

  @Test
  void deveResponderVigaSemLajeOuPilar() throws Exception {
    mockMvc
        .perform(requisicao(corpo(false, true, false)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.distribuicaoEstrutural.paineis", hasSize(1)))
        .andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].comprimento").value(8.0))
        .andExpect(jsonPath("$.distribuicaoEstrutural.paineis[*].resultadoViga", hasSize(1)))
        .andExpect(jsonPath("$.distribuicaoEstrutural.pilares", hasSize(0)))
        .andExpect(
            jsonPath(
                "$.avaliacaoConfiguracao.ressalvas",
                hasItems(
                    "A viga foi calculada como um único trecho preliminar, mas não possui pilares configurados para materializar seus apoios.")));
  }

  @Test
  void deveDimensionarVigaAutomaticamenteQuandoLajeNaoInformaLargura() throws Exception {
    mockMvc
        .perform(requisicao(corpo(true, false, false)))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath(
                "$.distribuicaoEstrutural.paineis[0].resultadoViga.largura",
                org.hamcrest.Matchers.greaterThan(0.12)))
        .andExpect(
            jsonPath(
                    "$.distribuicaoEstrutural.paineis[0].resultadoViga.resistenciaFlexao.secaoAtende")
                .value(true))
        .andExpect(
            jsonPath(
                "$.distribuicaoEstrutural.paineis[0].resultadoViga.memoriaCalculo",
                org.hamcrest.Matchers.containsString("selecionada automaticamente")))
        .andExpect(
            jsonPath(
                "$.distribuicaoEstrutural.paineis[0].resultadoViga.parcelasCarga[*].codigo",
                hasItems("LAJE_PERMANENTE_ADICIONAL", "LAJE_SOBRECARGA")));
  }

  @Test
  void deveSelecionarSecaoMinimaEEncaminharCargaDaParedeNoCasoAutomaticoSimples() throws Exception {
    String resposta =
        mockMvc
            .perform(
                requisicao(
                    """
			{"comprimento":4,"altura":2.8,"espessura":0.09,"codigoMaterial":"BLOCO_CERAMICO",
			 "viga":{"fck":25}}
			"""))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);
    JsonNode viga =
        new ObjectMapper()
            .readTree(resposta)
            .path("distribuicaoEstrutural")
            .path("paineis")
            .get(0)
            .path("resultadoViga");

    // q_parede = 0,7 kN/m² × 2,8 m = 1,96 kN/m; altura preliminar = 4/10 = 0,40 m.
    // Com b=0,12 m, q_pp=0,12 × 0,40 × 25 = 1,20 kN/m e M_d=1,35×2,40 + 1,50×3,92 = 9,12 kN·m.
    assertThat(viga.path("largura").decimalValue()).isEqualByComparingTo("0.12");
    assertThat(viga.path("alturaAdotada").decimalValue()).isEqualByComparingTo("0.40");
    assertThat(parcela(viga.path("parcelasCarga"), "PAREDE").path("valor").decimalValue())
        .isEqualByComparingTo("1.96");
    assertThat(
            parcela(viga.path("parcelasCarga"), "PESO_PROPRIO_VIGA").path("valor").decimalValue())
        .isEqualByComparingTo("1.2000000");
    assertThat(viga.path("resistenciaFlexao").path("momentoSolicitanteKNm").decimalValue())
        .isEqualByComparingTo("9.12000000");
    assertThat(viga.path("resistenciaFlexao").path("secaoAtende").asBoolean()).isTrue();
  }

  private JsonNode parcela(JsonNode parcelas, String codigo) {
    for (JsonNode parcela : parcelas)
      if (codigo.equals(parcela.path("codigo").asText())) return parcela;
    throw new AssertionError("Parcela ausente: " + codigo);
  }

  @Test
  void deveDimensionarVigaAutomaticamenteQuandoLajeEPilarNaoInformamLargura() throws Exception {
    mockMvc
        .perform(requisicao(corpo(true, false, true)))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath(
                "$.distribuicaoEstrutural.paineis[0].resultadoViga.largura",
                org.hamcrest.Matchers.greaterThanOrEqualTo(0.12)))
        .andExpect(
            jsonPath(
                    "$.distribuicaoEstrutural.paineis[0].resultadoViga.resistenciaFlexao.secaoAtende")
                .value(true))
        .andExpect(jsonPath("$.distribuicaoEstrutural.pilares", hasSize(3)))
        .andExpect(
            jsonPath("$.distribuicaoEstrutural.pilares[0].resultadoPilar.codigoRegra")
                .value("PILAR-GEO-001"));
  }

  @Test
  void deveResponderLajeEVigaSemPilar() throws Exception {
    mockMvc
        .perform(requisicao(corpo(true, true, false)))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath(
                "$.distribuicaoEstrutural.paineis[0].resultadoViga.parcelasCarga[*].codigo",
                hasItems("LAJE_PERMANENTE_ADICIONAL", "LAJE_SOBRECARGA")))
        .andExpect(jsonPath("$.distribuicaoEstrutural.pilares", hasSize(0)))
        .andExpect(
            jsonPath(
                "$.avaliacaoConfiguracao.ressalvas",
                hasItems(
                    "A viga foi calculada como um único trecho preliminar, mas não possui pilares configurados para materializar seus apoios.")));
  }

  @Test
  void deveResponderVigaEPilarSemLaje() throws Exception {
    mockMvc
        .perform(requisicao(corpo(false, true, true)))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath(
                "$.distribuicaoEstrutural.paineis[0].resultadoViga.parcelasCarga[*].codigo",
                hasItems("PESO_PROPRIO_VIGA", "PAREDE")))
        .andExpect(
            jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.resistenciaFlexao.estado")
                .value("CALCULADO_COMPARAVEL"))
        .andExpect(jsonPath("$.distribuicaoEstrutural.pilares[*].resultadoPilar", hasSize(3)))
        .andExpect(jsonPath("$.avaliacaoConfiguracao.impedimentos", hasSize(0)));
  }

  @Test
  void deveAceitarDimensaoOmitidaDoPilarEExporPadraoNaCena() throws Exception {
    mockMvc
        .perform(
            requisicao(
                """
			{"comprimento":8,"altura":3,"espessura":0.09,"codigoMaterial":"BLOCO_CERAMICO",
			 "viga":{"largura":0.12,"fck":25},"pilar":{"alturaLivre":3}}
			"""))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.distribuicaoEstrutural.pilares", hasSize(3)))
        .andExpect(jsonPath("$.distribuicaoEstrutural.pilares[0].dimensaoLongitudinal").value(0.19))
        .andExpect(
            jsonPath("$.distribuicaoEstrutural.pilares[1].resultadoPilar.menorDimensao")
                .value(0.19));
  }

  @Test
  void deveResponderLajeVigaEPilar() throws Exception {
    String resposta =
        mockMvc
            .perform(requisicao(corpo(true, true, true)))
            .andExpect(status().isOk())
            .andExpect(
                jsonPath(
                    "$.distribuicaoEstrutural.paineis[0].resultadoViga.parcelasCarga[*].codigo",
                    hasItems("LAJE_PERMANENTE_ADICIONAL", "LAJE_SOBRECARGA")))
            .andExpect(jsonPath("$.distribuicaoEstrutural.paineis[*].resultadoViga", hasSize(2)))
            .andExpect(
                jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.limiteCargaLaje.estado")
                    .value("CALCULADO_COMPARAVEL"))
            .andExpect(
                jsonPath(
                        "$.distribuicaoEstrutural.paineis[0].resultadoViga.limiteCargaLaje.cargaSolicitanteKN")
                    .isNumber())
            .andExpect(
                jsonPath(
                        "$.distribuicaoEstrutural.paineis[0].resultadoViga.limiteCargaLaje.limiteResistenteKN")
                    .isNumber())
            .andExpect(jsonPath("$.distribuicaoEstrutural.pilares[*].resultadoPilar", hasSize(3)))
            .andExpect(
                jsonPath("$.distribuicaoEstrutural.pilares[0].resultadoPilar.limiteCarga.estado")
                    .value("CALCULADO_COMPARAVEL"))
            .andExpect(
                jsonPath(
                        "$.distribuicaoEstrutural.pilares[0].resultadoPilar.limiteCarga.cargaSolicitanteKN")
                    .isNumber())
            .andExpect(
                jsonPath(
                        "$.distribuicaoEstrutural.pilares[0].resultadoPilar.limiteCarga.limiteResistenteKN")
                    .isNumber())
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);

    JsonNode analise = new ObjectMapper().readTree(resposta);
    for (JsonNode painel : analise.path("distribuicaoEstrutural").path("paineis")) {
      JsonNode viga = painel.path("resultadoViga");
      JsonNode flexao = viga.path("resistenciaFlexao");
      assertThat(flexao.path("cargaSolicitanteEquivalenteKN").decimalValue())
          .isLessThanOrEqualTo(flexao.path("limiteCargaEquivalenteKN").decimalValue());
      JsonNode limiteLaje = viga.path("limiteCargaLaje");
      assertThat(limiteLaje.path("cargaSolicitanteKN").decimalValue())
          .isLessThanOrEqualTo(limiteLaje.path("limiteResistenteKN").decimalValue());
    }
    for (JsonNode pilar : analise.path("distribuicaoEstrutural").path("pilares")) {
      JsonNode limite = pilar.path("resultadoPilar").path("limiteCarga");
      assertThat(limite.path("cargaSolicitanteKN").decimalValue())
          .isLessThanOrEqualTo(limite.path("limiteResistenteKN").decimalValue());
    }
    assertThat(analise.path("avaliacaoConfiguracao").path("estado").asText())
        .isEqualTo("CONFIGURACAO_COERENTE");
    assertThat(analise.path("avaliacaoConfiguracao").path("titulo").asText())
        .isEqualTo("Configuração coerente");
    assertThat(analise.path("avaliacaoConfiguracao").path("impedimentos")).isEmpty();
  }

  @Test
  void deveUsarLarguraAutomaticaEConcretoPadraoQuandoObjetoDeVigaVazio() throws Exception {
    mockMvc
        .perform(
            requisicao(
                "{\"comprimento\":8,\"altura\":2.8,\"espessura\":0.09,\"codigoMaterial\":\"BLOCO_CERAMICO\",\"viga\":{}}"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath(
                "$.distribuicaoEstrutural.paineis[0].resultadoViga.largura",
                org.hamcrest.Matchers.greaterThanOrEqualTo(0.12)))
        .andExpect(
            jsonPath(
                    "$.distribuicaoEstrutural.paineis[0].resultadoViga.resistenciaFlexao.secaoAtende")
                .value(true))
        .andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.fck").value(25))
        .andExpect(
            jsonPath(
                "$.distribuicaoEstrutural.paineis[0].resultadoViga.memoriaCalculo",
                org.hamcrest.Matchers.containsString("selecionada automaticamente")));
  }

  @Test
  void deveAdotarC25ParaVigaSemClasseInformada() throws Exception {
    mockMvc
        .perform(
            requisicao(
                "{\"comprimento\":8,\"altura\":2.8,\"espessura\":0.09,\"codigoMaterial\":\"BLOCO_CERAMICO\",\"viga\":{\"largura\":0.12}}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.fck").value(25));
  }

  @Test
  void deveExporElementosLocaisComRastreabilidadeNoContratoReal() throws Exception {
    String resposta =
        mockMvc
            .perform(
                requisicao(
                    """
			{"comprimento":8,"altura":3,"espessura":0.09,"codigoMaterial":"BLOCO_CERAMICO",
			 "aberturas":[{"tipo":"JANELA","largura":1.2,"altura":1,"quantidade":1,"centroHorizontal":2,"distanciaPiso":0.9}]}
			"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.elementosVao", hasSize(2)))
            .andExpect(jsonPath("$.elementosVao[*].tipoElemento", hasItems("VERGA", "CONTRAVERGA")))
            .andExpect(
                jsonPath("$.elementosVao[0].estadoVerificacaoEstrutural").value("NAO_VERIFICADO"))
            .andExpect(jsonPath("$.elementosVao[0].fonte").exists())
            .andExpect(jsonPath("$.elementosVao[0].memoriaCalculo").exists())
            .andExpect(jsonPath("$.elementosVao[0].solicitacao.codigoRegra").value("VERGA-SOL-001"))
            .andExpect(jsonPath("$.elementosVao[0].solicitacao.aplicavel").value(true))
            .andExpect(
                jsonPath("$.elementosVao[0].solicitacao.limiteCarga.estado")
                    .value("CALCULADO_COMPARAVEL"))
            .andExpect(
                jsonPath("$.elementosVao[0].solicitacao.limiteCarga.cargaSolicitanteKN").isNumber())
            .andExpect(
                jsonPath("$.elementosVao[0].solicitacao.limiteCarga.limiteResistenteKN").isNumber())
            .andExpect(
                jsonPath("$.elementosVao[1].solicitacao.codigoRegra").value("CONTRAVERGA-SOL-001"))
            .andExpect(
                jsonPath("$.elementosVao[1].solicitacao.limiteCarga.estado")
                    .value("CALCULADO_COMPARAVEL"))
            .andExpect(
                jsonPath("$.elementosVao[1].solicitacao.limiteCarga.cargaSolicitanteKN").isNumber())
            .andExpect(
                jsonPath("$.elementosVao[1].solicitacao.limiteCarga.limiteResistenteKN").isNumber())
            .andExpect(
                jsonPath("$.elementosVao[1].solicitacao.limiteCarga.limitacoes")
                    .value(org.hamcrest.Matchers.containsString("vão livre")))
            .andExpect(jsonPath("$.elementosVao[1].solicitacao.pesoPorArea").value(2.5))
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);

    JsonNode totais =
        new ObjectMapper().readTree(resposta).path("consolidacaoMateriais").path("totais");
    JsonNode pecas = totalPorMaterial(totais, "Peça pré-moldada de concreto armado");
    assertThat(pecas.path("material").asText()).isEqualTo("Peça pré-moldada de concreto armado");
    assertThat(pecas.path("unidade").asText()).isEqualTo("L");
    assertThat(pecas.path("quantidade").decimalValue()).isEqualByComparingTo("34");
    assertThat(pecas.path("parcelas")).hasSize(2);
    assertThat(pecas.path("parcelas").get(0).path("origem").asText()).isEqualTo("Verga 1");
    assertThat(pecas.path("parcelas").get(0).path("quantidade").decimalValue())
        .isEqualByComparingTo("14");
    assertThat(pecas.path("parcelas").get(0).path("fonte").asText()).contains("105037");
    assertThat(pecas.path("parcelas").get(1).path("origem").asText()).isEqualTo("Contraverga 1");
    assertThat(pecas.path("parcelas").get(1).path("quantidade").decimalValue())
        .isEqualByComparingTo("20");
    assertThat(pecas.path("parcelas").get(1).path("fonte").asText()).contains("105040");

    JsonNode argamassaPecas = totalPorMaterial(totais, "Argamassa de assentamento de peças 1:2:9");
    assertThat(argamassaPecas.path("material").asText())
        .isEqualTo("Argamassa de assentamento de peças 1:2:9");
    assertThat(argamassaPecas.path("unidade").asText()).isEqualTo("L");
    assertThat(argamassaPecas.path("quantidade").decimalValue()).isEqualByComparingTo("4.42");
    assertThat(argamassaPecas.path("parcelas")).hasSize(2);
    assertThat(argamassaPecas.path("parcelas").get(0).path("quantidade").decimalValue())
        .isEqualByComparingTo("1.82");
    assertThat(argamassaPecas.path("parcelas").get(0).path("memoriaCalculo").asText())
        .contains("1.40 m", "0.0013 m³/m");
    assertThat(argamassaPecas.path("parcelas").get(1).path("quantidade").decimalValue())
        .isEqualByComparingTo("2.60");
    assertThat(argamassaPecas.path("parcelas").get(1).path("memoriaCalculo").asText())
        .contains("2.00 m", "0.0013 m³/m");
  }

  private JsonNode totalPorMaterial(JsonNode totais, String material) {
    var encontrados = new java.util.ArrayList<JsonNode>();
    totais.forEach(
        total -> {
          if (material.equals(total.path("material").asText())) encontrados.add(total);
        });
    assertThat(encontrados).as("total do material %s", material).hasSize(1);
    return encontrados.getFirst();
  }

  @Test
  void deveConterUltimoPilarInteiramenteNoFimDaParedeLonga() throws Exception {
    mockMvc
        .perform(
            requisicao(
                """
			{"comprimento":80,"altura":3,"espessura":0.09,"codigoMaterial":"BLOCO_CERAMICO",
			 "viga":{"largura":0.12,"fck":25},
			 "pilar":{"alturaLivre":3,"posicao":"EXTREMIDADE","menorDimensao":0.19}}
			"""))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.distribuicaoEstrutural.quantidadePaineis").value(18))
        .andExpect(jsonPath("$.distribuicaoEstrutural.quantidadePilares").value(19))
        .andExpect(
            jsonPath("$.distribuicaoEstrutural.pilares[18].posicaoLongitudinal").value(79.905))
        .andExpect(jsonPath("$.distribuicaoEstrutural.pilares[18].inicioHorizontal").value(79.81))
        .andExpect(jsonPath("$.distribuicaoEstrutural.pilares[18].fimHorizontal").value(80.0));
  }

  private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder requisicao(
      String conteudo) {
    return post("/api/analises-geometricas")
        .contentType(MediaType.APPLICATION_JSON)
        .content(conteudo);
  }

  private String corpoSemElementos() {
    return corpo(false, false, false);
  }

  private String corpo(boolean possuiLaje, boolean possuiViga, boolean possuiPilar) {
    String viga = "";
    if (possuiLaje || possuiViga) {
      String dadosViga = possuiViga ? "\"largura\":0.12,\"fck\":25" : "";
      String dadosLaje =
          possuiLaje
              ? (dadosViga.isEmpty() ? "" : ",")
                  + "\"cargaLajePorArea\":4,\"areaInfluenciaLaje\":8,\"espessuraLaje\":0.12,\"tipoUsoLaje\":\"RESIDENCIAL_GERAL\""
              : "";
      viga = ",\"viga\":{" + dadosViga + dadosLaje + "}";
    }
    String pilar =
        possuiPilar
            ? ",\"pilar\":{\"alturaLivre\":2.8,\"posicao\":\"EXTREMIDADE\",\"menorDimensao\":0.19}"
            : "";
    return "{\"comprimento\":8,\"altura\":2.8,\"espessura\":0.09,"
        + "\"codigoMaterial\":\"BLOCO_CERAMICO\""
        + viga
        + pilar
        + "}";
  }
}
