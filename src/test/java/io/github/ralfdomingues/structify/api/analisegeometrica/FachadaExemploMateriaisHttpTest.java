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
  private final MockMvc api =
      MockMvcBuilders.standaloneSetup(
              new AnaliseGeometricaController(new AnaliseGeometricaService()))
          .build();
  private final ObjectMapper json = new ObjectMapper();

  @Test
  void deveExibirParedeQuatroDaMadeiraV26ComoCoerenteComApoiosCompartilhados() throws Exception {
    String corpo =
        """
			{"comprimento":8,"altura":2.8,"espessura":0.10,
			 "codigoMaterial":"TABUA_E_MATA_JUNTA",
			 "aberturas":[
			   {"tipo":"PORTA","largura":0.8,"altura":2.1,"quantidade":1,"centroHorizontal":1.3,"distanciaPiso":0},
			   {"tipo":"PORTA","largura":0.8,"altura":2.1,"quantidade":1,"centroHorizontal":5,"distanciaPiso":0},
			   {"tipo":"PORTA","largura":0.8,"altura":2.1,"quantidade":1,"centroHorizontal":7,"distanciaPiso":0}],
			 "estruturaMadeira":{"larguraPilar":0.25,
			   "cargaPisoCompartilhadoPermanente":4,
			   "cargaPisoCompartilhadoVariavel":18},
			 "posicoesApoiosIntermediarios":[4,6]}
			""";
    String resposta =
        api.perform(
                post("/api/analises-geometricas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(corpo))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);
    JsonNode analise = json.readTree(resposta);
    assertThat(analise.path("avaliacaoConfiguracao").path("estado").asText())
        .as("Impedimentos: %s", analise.path("avaliacaoConfiguracao").path("impedimentos"))
        .isEqualTo("CONFIGURACAO_COERENTE");
  }

  @Test
  void deveUsarApoiosInformadosParaEsteiosDeMadeiraPeloHttp() throws Exception {
    String corpo =
        """
			{"comprimento":16,"altura":2.8,"espessura":0.10,
			 "codigoMaterial":"TABUA_E_MATA_JUNTA","aberturas":[],
			 "estruturaMadeira":{"larguraPilar":0.25},
			 "posicoesApoiosIntermediarios":[5,10.5]}
			""";
    String resposta =
        api.perform(
                post("/api/analises-geometricas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(corpo))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);
    JsonNode paineis = json.readTree(resposta).path("casaAraucaria").path("paineis");
    assertThat(paineis).hasSize(3);
    assertThat(paineis.get(0).path("fim").decimalValue()).isEqualByComparingTo("5");
    assertThat(paineis.get(1).path("fim").decimalValue()).isEqualByComparingTo("10.5");
  }

  @Test
  void deveManterFachadasDeExemploDeAlvenariaDentroDosLimites() throws Exception {
    for (String material : new String[] {"BLOCO_CERAMICO", "BLOCO_CONCRETO"}) {
      String corpo =
          """
				{"comprimento":8,"altura":2.8,"espessura":0.09,"codigoMaterial":"%s",
				 "aberturas":[
				  {"tipo":"JANELA","largura":1.2,"altura":1.2,"quantidade":1,"centroHorizontal":1.775,"distanciaPiso":0.8},
				  {"tipo":"PORTA","largura":0.9,"altura":2.1,"quantidade":1,"centroHorizontal":4.697},
				  {"tipo":"JANELA","largura":1.2,"altura":1.2,"quantidade":1,"centroHorizontal":6.30,"distanciaPiso":0.8}],
				 "viga":{"largura":0.36,"fck":25,"cargaLajePorArea":4,"areaInfluenciaLaje":8,"vaoLaje":2,
				  "espessuraLaje":0.10,"tipoUsoLaje":"RESIDENCIAL_GERAL"},
				 "pilar":{"alturaLivre":2.8,"menorDimensao":0.19}}
				"""
              .formatted(material);
      String resposta =
          api.perform(
                  post("/api/analises-geometricas")
                      .contentType(MediaType.APPLICATION_JSON)
                      .content(corpo))
              .andExpect(status().isOk())
              .andReturn()
              .getResponse()
              .getContentAsString(StandardCharsets.UTF_8);
      JsonNode analise = json.readTree(resposta);
      assertParedeSemLimiteArtificial(analise);
      BigDecimal pesoPorArea = material.equals("BLOCO_CERAMICO") ? bd("0.7") : bd("1.1");
      BigDecimal acaoParede =
          pesoPorArea.multiply(bd("17.63")).divide(bd("8"), 8, RoundingMode.HALF_UP);
      assertThat(valor(regraPorCodigo(analise, "CARGA_LINEAR_PAREDE_001"), "valor"))
          .isEqualByComparingTo(acaoParede);
      assertThat(valor(regraPorCodigo(analise, "RESISTENCIA_PAREDE_001"), "valor"))
          .isEqualByComparingTo(material.equals("BLOCO_CERAMICO") ? "79.9474" : "120.7949");
      assertThat(analise.path("avaliacaoConfiguracao").path("estado").asText())
          .as(
              "Material %s; impedimentos: %s",
              material, analise.path("avaliacaoConfiguracao").path("impedimentos"))
          .isEqualTo("CONFIGURACAO_COERENTE");
      assertThat(analise.path("distribuicaoEstrutural").path("paineis")).hasSize(2);
      assertThat(analise.path("distribuicaoEstrutural").path("pilares")).hasSize(3);
      BigDecimal pesoDistribuido = BigDecimal.ZERO;
      for (int indice = 0; indice < 2; indice++) {
        JsonNode painel = analise.path("distribuicaoEstrutural").path("paineis").get(indice);
        JsonNode viga = painel.path("resultadoViga");
        BigDecimal areaPainel = indice == 0 ? bd("9.76") : bd("7.87");
        BigDecimal acaoPainel =
            pesoPorArea.multiply(areaPainel).divide(bd("4"), 8, RoundingMode.HALF_UP);
        assertThat(valor(viga, "largura")).isEqualByComparingTo("0.36");
        assertThat(valor(viga, "alturaAdotada")).isEqualByComparingTo("0.40");
        assertThat(valor(viga.path("resistenciaFlexao"), "limiteCargaEquivalenteKN"))
            .isCloseTo(bd("71.5722"), org.assertj.core.data.Offset.offset(bd("0.001")));
        assertThat(valor(viga.path("resistenciaFlexao"), "cargaSolicitanteEquivalenteKN"))
            .isLessThan(valor(viga.path("resistenciaFlexao"), "limiteCargaEquivalenteKN"));
        JsonNode parcelaParede = null;
        for (JsonNode parcela : viga.path("parcelasCarga"))
          if ("PAREDE".equals(parcela.path("codigo").asText())) parcelaParede = parcela;
        assertThat(parcelaParede).isNotNull();
        assertThat(valor(parcelaParede, "valor")).isEqualByComparingTo(acaoPainel);
        pesoDistribuido = pesoDistribuido.add(valor(parcelaParede, "valor").multiply(bd("4")));
        BigDecimal vao = valor(viga, "vao");
        BigDecimal cargaLinear = valor(viga, "cargaCaracteristicaTotal");
        BigDecimal reacaoEsperada = cargaLinear.multiply(vao).divide(bd("2"));
        assertThat(valor(viga, "reacaoApoioA")).isEqualByComparingTo(reacaoEsperada);
        assertThat(valor(viga, "reacaoApoioB")).isEqualByComparingTo(reacaoEsperada);
        assertThat(valor(viga, "momentoFletorCaracteristicoMaximo"))
            .isEqualByComparingTo(
                cargaLinear.multiply(vao.pow(2)).divide(bd("8"), 8, RoundingMode.HALF_UP));
        JsonNode resistencia = viga.path("resistenciaFlexao");
        assertThat(valor(resistencia, "cargaSolicitanteEquivalenteKN"))
            .isEqualByComparingTo(
                valor(resistencia, "momentoSolicitanteKNm")
                    .multiply(bd("8"))
                    .divide(vao, 8, RoundingMode.HALF_UP));
        assertThat(valor(viga.path("limiteCargaLaje"), "cargaSolicitanteKN"))
            .as("A laje deve usar o vão transversal informado de 2 m")
            .isEqualByComparingTo("15.750");
      }
      assertThat(pesoDistribuido).isEqualByComparingTo(pesoPorArea.multiply(bd("17.63")));
      for (JsonNode pilar : analise.path("distribuicaoEstrutural").path("pilares")) {
        JsonNode calculo = pilar.path("resultadoPilar");
        assertThat(valor(calculo.path("limiteCarga"), "cargaSolicitanteKN"))
            .isEqualByComparingTo(valor(calculo, "solicitacaoTotalDeCalculo"));
      }
      conferirTotal(
          analise.path("consolidacaoMateriais").path("totais"),
          material.equals("BLOCO_CERAMICO")
              ? "Blocos cerâmicos 9 x 19 x 19 cm"
              : "Blocos de concreto 9 x 19 x 39 cm",
          "un",
          material.equals("BLOCO_CERAMICO") ? bd("477") : bd("230"));
    }
  }

  @Test
  void deveManterFachadaDeExemploDeMadeiraDentroDosLimites() throws Exception {
    String resposta =
        api.perform(
                post("/api/analises-geometricas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        """
				{"comprimento":8,"altura":2.8,"espessura":0.10,"codigoMaterial":"TABUA_E_MATA_JUNTA",
				 "aberturas":[
				  {"tipo":"JANELA","largura":1.2,"altura":1.2,"quantidade":1,"centroHorizontal":1.775,"distanciaPiso":0.8},
				  {"tipo":"PORTA","largura":0.9,"altura":2.1,"quantidade":1,"centroHorizontal":4.697},
				  {"tipo":"JANELA","largura":1.2,"altura":1.2,"quantidade":1,"centroHorizontal":6.30,"distanciaPiso":0.8}],
				 "estruturaMadeira":{"larguraPilar":0.19,"pisoSuperior":{"profundidade":3,"espessura":0.025,
				  "tipoUso":"RESIDENCIAL_GERAL"}}}
				"""))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);
    JsonNode analise = json.readTree(resposta);
    assertParedeSemLimiteArtificial(analise);
    JsonNode avaliacao = analise.path("avaliacaoConfiguracao");
    assertThat(avaliacao.path("estado").asText())
        .as("Impedimentos: %s", avaliacao.path("impedimentos"))
        .isEqualTo("CONFIGURACAO_COERENTE");
    JsonNode casa = analise.path("casaAraucaria");
    assertThat(casa.path("paineis")).hasSize(2);
    assertThat(casa.path("inventarioEstrutura").path("pecas")).hasSize(7);
    assertThat(casa.path("pisoSuperior").path("barrotes")).hasSize(16);
    JsonNode painel1 = casa.path("paineis").get(0).path("vedacao");
    JsonNode painel2 = casa.path("paineis").get(1).path("vedacao");
    assertThat(valor(painel1, "areaTabuas")).isEqualByComparingTo("9.34");
    assertThat(valor(painel2, "areaTabuas")).isEqualByComparingTo("7.45");
    for (JsonNode painel : casa.path("paineis")) {
      JsonNode vedacao = painel.path("vedacao");
      assertThat(valor(vedacao, "pesoProprio"))
          .isEqualByComparingTo(valor(vedacao, "volumeTotal").multiply(bd("5.3955")));
      assertThat(valor(vedacao, "cargaLinearMedia"))
          .isEqualByComparingTo(
              valor(vedacao, "pesoProprio").divide(bd("4"), 12, RoundingMode.HALF_UP));
    }
    assertThat(valor(painel1, "cargaLinearMedia"))
        .isGreaterThan(valor(painel2, "cargaLinearMedia"));
    BigDecimal pesoDoisPaineis = valor(painel1, "pesoProprio").add(valor(painel2, "pesoProprio"));
    assertThat(
            valor(painel1, "cargaLinearMedia")
                .add(valor(painel2, "cargaLinearMedia"))
                .multiply(bd("4")))
        .isEqualByComparingTo(pesoDoisPaineis);
    assertThat(
            valor(regraPorCodigo(analise, "CARGA_LINEAR_MADEIRA_001"), "valor").multiply(bd("8")))
        .isCloseTo(pesoDoisPaineis, org.assertj.core.data.Offset.offset(bd("0.000001")));
    for (int indice = 0; indice < 2; indice++) {
      JsonNode baldrame = casa.path("solicitacoes").path("baldrames").get(indice);
      JsonNode vedacao = casa.path("paineis").get(indice).path("vedacao");
      JsonNode parcelaVedacao = null;
      for (JsonNode parcela : baldrame.path("parcelasCarga"))
        if ("VEDACAO".equals(parcela.path("codigo").asText())) parcelaVedacao = parcela;
      assertThat(parcelaVedacao).isNotNull();
      assertThat(valor(parcelaVedacao, "valorLinear"))
          .isEqualByComparingTo(valor(vedacao, "cargaLinearMedia"));
      assertThat(valor(baldrame.path("resistenciaFlexao"), "limiteCargaEquivalenteKN"))
          .isPositive();
    }
    assertThat(valor(regraPorCodigo(analise, "RESISTENCIA_PAREDE_001"), "valor"))
        .isBetween(bd("7.70"), bd("7.71"));
    conferirTotal(
        analise.path("consolidacaoMateriais").path("totais"),
        "Tábuas verticais de fechamento",
        "un",
        bd("21"));
    conferirTotal(
        analise.path("consolidacaoMateriais").path("totais"),
        "Mata-juntas das faces interna e externa",
        "un",
        bd("66"));
    for (String tipo : new String[] {"baldrames", "frechais"})
      for (JsonNode peca : casa.path("solicitacoes").path(tipo)) {
        assertThat(valor(peca, "cargaTotal"))
            .isEqualByComparingTo(
                valor(peca, "cargaLinearTotal").multiply(valor(peca, "vaoAcoes")));
        BigDecimal reacaoEsperada =
            valor(peca, "cargaTotal").divide(bd("2"), 10, RoundingMode.HALF_UP);
        assertThat(valor(peca, "reacaoApoioA")).isEqualByComparingTo(reacaoEsperada);
        assertThat(valor(peca, "reacaoApoioB")).isEqualByComparingTo(reacaoEsperada);
        assertThat(
                valor(peca, "momentoPermanenteCaracteristico")
                    .add(valor(peca, "momentoVariavelCaracteristico")))
            .isEqualByComparingTo(valor(peca, "momentoFletorMaximo"));
        // O dimensionamento e os esforços usam a mesma seção cadastrada no inventário da peça.
        JsonNode pecaInventario =
            procurarPeca(casa.path("inventarioEstrutura").path("pecas"), tipo);
        assertThat(valor(pecaInventario, "larguraSecao")).isEqualByComparingTo("0.10");
        assertThat(valor(pecaInventario, "alturaOuProfundidadeSecao")).isEqualByComparingTo("0.38");
        assertLimiteFlexao(peca.path("resistenciaFlexao"), valor(peca, "vao"), tipo);
      }
    for (JsonNode limite : casa.path("solicitacoes").path("limitesCargaPilares"))
      assertThat(valor(limite, "cargaSolicitanteKN"))
          .isLessThanOrEqualTo(valor(limite, "limiteResistenteKN"));
    for (JsonNode barrote : casa.path("pisoSuperior").path("barrotes")) {
      JsonNode solicitacao = barrote.path("solicitacao");
      assertThat(valor(solicitacao, "largura")).isEqualByComparingTo("0.08");
      assertThat(valor(solicitacao, "altura")).isEqualByComparingTo("0.20");
      BigDecimal reacaoEsperada =
          valor(solicitacao, "cargaTotal").divide(bd("2"), 10, RoundingMode.HALF_UP);
      assertThat(valor(solicitacao, "reacaoApoioA")).isEqualByComparingTo(reacaoEsperada);
      assertThat(valor(solicitacao, "reacaoApoioB")).isEqualByComparingTo(reacaoEsperada);
      assertLimiteFlexao(
          barrote.path("solicitacao").path("resistenciaFlexao"),
          valor(barrote.path("solicitacao"), "vao"),
          "barrote");
    }
    JsonNode piso = casa.path("pisoSuperior");
    BigDecimal volumeBarrotesConferido =
        BigDecimal.valueOf(piso.path("barrotes").size())
            .multiply(valor(piso.path("barrotes").get(0).path("solicitacao"), "vao"))
            .multiply(bd("0.08"))
            .multiply(bd("0.20"));
    assertThat(valor(piso, "volumeBarrotes")).isEqualByComparingTo(volumeBarrotesConferido);
    assertThat(valor(piso, "volumeAssoalho"))
        .isEqualByComparingTo(valor(piso, "area").multiply(valor(piso, "espessuraAssoalho")));
    assertThat(valor(piso, "volumeTotal"))
        .isEqualByComparingTo(valor(piso, "volumeBarrotes").add(valor(piso, "volumeAssoalho")));
  }

  private JsonNode procurarPeca(JsonNode pecas, String tipoPlural) {
    String tipo = tipoPlural.equals("baldrames") ? "BALDRAME" : "FRECHAL";
    for (JsonNode peca : pecas) if (tipo.equals(peca.path("tipo").asText())) return peca;
    throw new AssertionError("Peça ausente no inventário: " + tipo);
  }

  private void assertParedeSemLimiteArtificial(JsonNode analise) {
    JsonNode carga = null;
    JsonNode resistencia = null;
    for (JsonNode regra : analise.path("resultadosRegrasTecnicas")) {
      if (regra.path("codigoRegra").asText().startsWith("CARGA_LINEAR_")) carga = regra;
      if (regra.path("codigoRegra").asText().equals("RESISTENCIA_PAREDE_001")) resistencia = regra;
    }
    assertThat(carga).isNotNull();
    assertThat(resistencia).isNotNull();
    assertThat(carga.path("unidade").asText()).isEqualTo("kN/m");
    assertThat(resistencia.path("unidade").asText()).isEqualTo("kN/m");
    assertThat(valor(resistencia, "valor")).isPositive();
    assertThat(resistencia.path("aplicavel").asBoolean()).isTrue();
    assertThat(resistencia.path("estadoVerificacaoEstrutural").asText())
        .isEqualTo("NAO_VERIFICADO");
    assertThat(resistencia.path("confiabilidadeRegra").asText())
        .isIn("REFERENCIA BRUTA FORA DA FAIXA DE ESBELTEZ", "MODELO TEORICO CONDICIONAL");
    assertThat(resistencia.path("fonte").asText()).isNotBlank();
    assertThat(resistencia.path("limitacoes").asText()).isNotBlank();
  }

  @Test
  void espessuraDeDezOuQuinzeCentimetrosAumentaOLimiteDeCadaSistema() throws Exception {
    for (String material :
        new String[] {"BLOCO_CERAMICO", "BLOCO_CONCRETO", "TABUA_E_MATA_JUNTA"}) {
      JsonNode dez = paredeSimples(material, "0.10");
      JsonNode quinze = paredeSimples(material, "0.15");
      JsonNode limiteDez = regraResistente(dez);
      JsonNode limiteQuinze = regraResistente(quinze);
      assertThat(limiteDez.path("estadoVerificacaoEstrutural").asText())
          .isEqualTo("NAO_VERIFICADO");
      assertThat(limiteQuinze.path("estadoVerificacaoEstrutural").asText())
          .isEqualTo("NAO_VERIFICADO");
      if (material.equals("TABUA_E_MATA_JUNTA")) {
        assertThat(valor(limiteQuinze, "valor")).isGreaterThan(valor(limiteDez, "valor"));
        assertThat(limiteQuinze.path("memoriaCalculo").asText())
            .contains("Espessura informada 0.15 m", "tábuas verticais de 3.75 cm");
      } else {
        assertThat(limiteDez.path("memoriaCalculo").asText())
            .contains("Espessura da parede 0.09 m");
        assertThat(limiteQuinze.path("memoriaCalculo").asText())
            .contains("Espessura da parede 0.14 m");
      }
    }
  }

  private JsonNode paredeSimples(String material, String espessura) throws Exception {
    String corpo =
        """
			{"comprimento":8,"altura":2.8,"espessura":%s,"codigoMaterial":"%s"}
			"""
            .formatted(espessura, material);
    String resposta =
        api.perform(
                post("/api/analises-geometricas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(corpo))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);
    return json.readTree(resposta);
  }

  private JsonNode regraResistente(JsonNode analise) {
    for (JsonNode regra : analise.path("resultadosRegrasTecnicas"))
      if ("RESISTENCIA_PAREDE_001".equals(regra.path("codigoRegra").asText())) return regra;
    throw new AssertionError("Resultado resistente da parede ausente");
  }

  private JsonNode regraPorCodigo(JsonNode analise, String codigo) {
    for (JsonNode regra : analise.path("resultadosRegrasTecnicas"))
      if (codigo.equals(regra.path("codigoRegra").asText())) return regra;
    throw new AssertionError("Regra ausente: " + codigo);
  }

  private void assertLimiteFlexao(JsonNode resistencia, BigDecimal vao, String elemento) {
    assertThat(resistencia.path("estado").asText())
        .as("Estado de resistência de %s", elemento)
        .isEqualTo("CALCULADO_COMPARAVEL");
    assertThat(valor(resistencia, "cargaSolicitanteEquivalenteKN"))
        .as("Solicitação e limite de %s", elemento)
        .isLessThanOrEqualTo(valor(resistencia, "limiteCargaEquivalenteKN"));
    assertThat(valor(resistencia, "cargaSolicitanteEquivalenteKN"))
        .as("M_d convertido para força total no mesmo vão de %s", elemento)
        .isCloseTo(
            valor(resistencia, "momentoSolicitanteKNm")
                .multiply(bd("8"))
                .divide(vao, 10, RoundingMode.HALF_UP),
            org.assertj.core.data.Offset.offset(bd("0.000000001")));
    assertThat(valor(resistencia, "limiteCargaEquivalenteKN"))
        .as("M_Rd convertido para força total no mesmo vão de %s", elemento)
        .isCloseTo(
            valor(resistencia, "momentoResistenteKNm")
                .multiply(bd("8"))
                .divide(vao, 10, RoundingMode.HALF_UP),
            org.assertj.core.data.Offset.offset(bd("0.000000001")));
  }

  @Test
  void deveReconciliarCadaPecaEFazerSomatoriaIndependenteDaFachadaDeExemplo() throws Exception {
    String resposta =
        api.perform(
                post("/api/analises-geometricas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        """
				{
				  "comprimento": 8, "altura": 2.8, "espessura": 0.09,
				  "codigoMaterial": "BLOCO_CERAMICO",
				  "aberturas": [
				    {"tipo":"JANELA","largura":1.2,"altura":1.2,"quantidade":1,"centroHorizontal":1.775,"distanciaPiso":0.8},
				    {"tipo":"PORTA","largura":0.9,"altura":2.1,"quantidade":1,"centroHorizontal":4.697},
				    {"tipo":"JANELA","largura":1.2,"altura":1.2,"quantidade":1,"centroHorizontal":6.30,"distanciaPiso":0.8}
				  ],
				  "viga":{"largura":0.36,"fck":25,"cargaLajePorArea":4,"areaInfluenciaLaje":8,"vaoLaje":2,
				    "espessuraLaje":0.10,"tipoUsoLaje":"RESIDENCIAL_GERAL"},
				  "pilar":{"alturaLivre":2.8,"menorDimensao":0.19}
				}
				"""))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);
    JsonNode analise = json.readTree(resposta);
    JsonNode totais = analise.path("consolidacaoMateriais").path("totais");

    // Oráculo independente das composições SINAPI 87519, 105037 e 105040.
    BigDecimal areaAberturas =
        bd("0.9").multiply(bd("2.1")).add(bd("1.2").multiply(bd("1.2")).multiply(bd("2")));
    BigDecimal areaLiquida = bd("8").multiply(bd("2.8")).subtract(areaAberturas);
    BigDecimal areaPecas =
        bd("0.10")
            .multiply(bd("1.4").multiply(bd("2")).add(bd("2.0").multiply(bd("2"))).add(bd("1.1")));
    BigDecimal areaBlocos = areaLiquida.subtract(areaPecas);
    assertThat(areaLiquida).isEqualByComparingTo("17.63");
    assertThat(areaBlocos).isEqualByComparingTo("16.84");
    conferirTotal(
        totais,
        "Blocos cerâmicos 9 x 19 x 19 cm",
        "un",
        areaBlocos.multiply(bd("28.31")).setScale(0, RoundingMode.CEILING));
    conferirTotal(
        totais,
        "Argamassa de assentamento 1:2:8",
        "L",
        areaBlocos.multiply(bd("0.0098")).setScale(4, RoundingMode.HALF_UP).multiply(LITROS));
    JsonNode pecas = conferirTotal(totais, "Peça pré-moldada de concreto armado", "L", bd("79"));
    JsonNode argamassaPecas =
        conferirTotal(totais, "Argamassa de assentamento de peças 1:2:9", "L", bd("10.27"));
    Map<String, BigDecimal> comprimentos =
        Map.of(
            "Verga 1",
            bd("1.4"),
            "Contraverga 1",
            bd("2.0"),
            "Verga 2",
            bd("1.1"),
            "Verga 3",
            bd("1.4"),
            "Contraverga 3",
            bd("2.0"));
    assertThat(pecas.path("parcelas")).hasSize(comprimentos.size());
    assertThat(argamassaPecas.path("parcelas")).hasSize(comprimentos.size());
    Set<String> origensPecas = new HashSet<>();
    for (JsonNode parcela : pecas.path("parcelas")) {
      origensPecas.add(parcela.path("origem").asText());
      assertThat(valor(parcela, "quantidade"))
          .isEqualByComparingTo(
              comprimentos
                  .get(parcela.path("origem").asText())
                  .multiply(bd("0.010"))
                  .multiply(LITROS));
    }
    assertThat(origensPecas).containsExactlyInAnyOrderElementsOf(comprimentos.keySet());
    Set<String> origensArgamassa = new HashSet<>();
    for (JsonNode parcela : argamassaPecas.path("parcelas")) {
      origensArgamassa.add(parcela.path("origem").asText());
      assertThat(valor(parcela, "quantidade"))
          .isEqualByComparingTo(
              comprimentos
                  .get(parcela.path("origem").asText())
                  .multiply(bd("0.0013"))
                  .multiply(LITROS));
    }
    assertThat(origensArgamassa).containsExactlyInAnyOrderElementsOf(comprimentos.keySet());

    JsonNode concreto = material(totais, "Concreto usinado bombeável C25");
    Map<String, BigDecimal> esperadoPorPeca = new HashMap<>();
    for (JsonNode painel : analise.path("distribuicaoEstrutural").path("paineis")) {
      JsonNode viga = painel.path("resultadoViga");
      esperadoPorPeca.put(
          "Viga " + painel.path("indice").asInt(),
          valor(viga, "vao")
              .multiply(valor(viga, "largura"))
              .multiply(valor(viga, "alturaAdotada"))
              .multiply(COEFICIENTE_C25)
              .multiply(LITROS));
    }
    for (JsonNode pilar : analise.path("distribuicaoEstrutural").path("pilares")) {
      JsonNode dimensoes = pilar.path("resultadoPilar");
      esperadoPorPeca.put(
          "Pilar " + pilar.path("indice").asInt(),
          valor(dimensoes, "areaAdotada")
              .multiply(valor(dimensoes, "alturaLivre"))
              .multiply(COEFICIENTE_C25)
              .multiply(LITROS));
    }
    esperadoPorPeca.put(
        "Laje (faixa de influência)",
        bd("8").multiply(bd("0.10")).multiply(COEFICIENTE_C25).multiply(LITROS));
    assertThat(esperadoPorPeca.get("Viga 1")).isEqualByComparingTo("635.328");
    assertThat(esperadoPorPeca.get("Viga 2")).isEqualByComparingTo("635.328");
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
    assertThat(somaConferida).isEqualByComparingTo("2487.52972");
  }

  private JsonNode conferirTotal(
      JsonNode totais, String nome, String unidade, BigDecimal esperado) {
    JsonNode material = material(totais, nome);
    assertThat(material.path("unidade").asText()).isEqualTo(unidade);
    assertThat(valor(material, "quantidade")).isEqualByComparingTo(esperado);
    BigDecimal soma = BigDecimal.ZERO;
    for (JsonNode parcela : material.path("parcelas"))
      soma = soma.add(valor(parcela, "quantidade"));
    assertThat(soma).isEqualByComparingTo(esperado);
    return material;
  }

  private JsonNode material(JsonNode totais, String nome) {
    for (JsonNode total : totais) if (nome.equals(total.path("material").asText())) return total;
    throw new AssertionError("Material ausente: " + nome);
  }

  private BigDecimal valor(JsonNode objeto, String campo) {
    return bd(objeto.path(campo).asText());
  }

  private BigDecimal bd(String texto) {
    return new BigDecimal(texto);
  }
}
