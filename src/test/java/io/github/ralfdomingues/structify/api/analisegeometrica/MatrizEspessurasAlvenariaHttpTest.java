package io.github.ralfdomingues.structify.api.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.ralfdomingues.structify.service.analisegeometrica.AnaliseGeometricaService;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * Percorre todas as bitolas controladas do SINAPI e as demais espessuras da tabela de ações NBR
 * 6120.
 */
class MatrizEspessurasAlvenariaHttpTest {
  private final MockMvc api =
      MockMvcBuilders.standaloneSetup(
              new AnaliseGeometricaController(new AnaliseGeometricaService()))
          .build();
  private final ObjectMapper json = new ObjectMapper();

  @ParameterizedTest(name = "{0}, parede {1} m")
  @CsvSource({
    "BLOCO_CERAMICO, 0.09, 1.96, 0.09",
    "BLOCO_CERAMICO, 0.115, 2.52, 0.115",
    "BLOCO_CERAMICO, 0.14, 3.08, 0.14",
    "BLOCO_CERAMICO, 0.15, 3.08, 0.14",
    "BLOCO_CERAMICO, 0.19, 3.08, 0.14",
    "BLOCO_CONCRETO, 0.065, 3.08, 0.09",
    "BLOCO_CONCRETO, 0.09, 3.08, 0.09",
    "BLOCO_CONCRETO, 0.115, 3.92, 0.14",
    "BLOCO_CONCRETO, 0.14, 3.92, 0.14",
    "BLOCO_CONCRETO, 0.15, 3.92, 0.14",
    "BLOCO_CONCRETO, 0.19, 5.04, 0.19"
  })
  void analisaCenarioCompletoEmCadaEspessuraDaTabela(
      String material, String espessura, String cargaEsperada, String referenciaSinapi)
      throws Exception {
    BigDecimal t = new BigDecimal(espessura);
    BigDecimal incremento = t.subtract(new BigDecimal("0.09")).max(BigDecimal.ZERO);
    // A geometria estrutural acompanha a parede: a própria viga mais larga também pesa mais.
    BigDecimal larguraViga =
        new BigDecimal("0.36")
            .add(incremento.multiply(new BigDecimal("2.0")))
            .setScale(2, java.math.RoundingMode.CEILING);
    BigDecimal menorDimensaoPilar =
        new BigDecimal("0.19")
            .add(incremento.multiply(new BigDecimal("0.6")))
            .setScale(2, java.math.RoundingMode.CEILING);
    String corpo =
        """
			{"comprimento":8,"altura":2.8,"espessura":%s,"codigoMaterial":"%s",
			 "aberturas":[
			  {"tipo":"JANELA","largura":1.2,"altura":1.2,"quantidade":1,"centroHorizontal":1.775,"distanciaPiso":0.8},
			  {"tipo":"PORTA","largura":0.9,"altura":2.1,"quantidade":1,"centroHorizontal":4.85},
			  {"tipo":"JANELA","largura":1.2,"altura":1.2,"quantidade":1,"centroHorizontal":6.50,"distanciaPiso":0.8}],
			 "viga":{"largura":%s,"fck":25,"cargaLajePorArea":4,"areaInfluenciaLaje":8,"vaoLaje":2,
			  "espessuraLaje":0.10,"tipoUsoLaje":"RESIDENCIAL_GERAL"},
			 "pilar":{"alturaLivre":2.8,"menorDimensao":%s}}
			"""
            .formatted(
                espessura,
                material,
                larguraViga.toPlainString(),
                menorDimensaoPilar.toPlainString());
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

    boolean referenciaExata = t.compareTo(new BigDecimal(referenciaSinapi)) == 0;
    assertThat(analise.path("avaliacaoConfiguracao").path("estado").asText())
        .as(
            "%s %s: %s",
            material, espessura, analise.path("avaliacaoConfiguracao").path("ressalvas"))
        .isEqualTo(referenciaExata ? "CONFIGURACAO_COERENTE" : "CONFIGURACAO_COM_RESSALVAS");
    assertThat(analise.path("avaliacaoConfiguracao").path("impedimentos")).isEmpty();
    BigDecimal espessuraAdotada = new BigDecimal(referenciaSinapi);
    if (referenciaExata) {
      assertThat(analise.path("estimativaMaterial").path("aviso").asText()).isEmpty();
    } else {
      String aviso = analise.path("estimativaMaterial").path("aviso").asText();
      assertThat(aviso)
          .contains(
              t.multiply(new BigDecimal("100"))
                  .stripTrailingZeros()
                  .toPlainString()
                  .replace('.', ','),
              espessuraAdotada
                  .multiply(new BigDecimal("100"))
                  .stripTrailingZeros()
                  .toPlainString()
                  .replace('.', ','));
      assertThat(analise.path("avaliacaoConfiguracao").path("ressalvas").toString())
          .contains(aviso);
    }
    assertThat(analise.path("areaLiquida").decimalValue()).isEqualByComparingTo("17.63");
    assertThat(analise.path("volume").decimalValue())
        .isEqualByComparingTo(new BigDecimal("17.63").multiply(espessuraAdotada));
    assertThat(analise.path("elementosVao")).hasSize(5);
    assertThat(analise.path("distribuicaoEstrutural").path("paineis")).hasSize(2);
    assertThat(analise.path("distribuicaoEstrutural").path("pilares")).hasSize(3);
    assertThat(analise.path("estimativaMaterial").path("memoriaCalculo").asText())
        .contains(
            new BigDecimal(referenciaSinapi)
                .multiply(new BigDecimal("100"))
                .stripTrailingZeros()
                .toPlainString()
                .replace('.', ','));

    JsonNode carga = regra(analise, "CARGA_LINEAR_PAREDE_001");
    JsonNode resistencia = regra(analise, "RESISTENCIA_PAREDE_001");
    BigDecimal pesoPorArea = new BigDecimal(cargaEsperada).divide(new BigDecimal("2.8"));
    assertThat(carga.path("valor").decimalValue())
        .isEqualByComparingTo(
            pesoPorArea
                .multiply(new BigDecimal("17.63"))
                .divide(new BigDecimal("8"), 8, java.math.RoundingMode.HALF_UP));
    assertThat(carga.path("confiabilidadeRegra").asText())
        .isEqualTo("APLICÁVEL COM REFERÊNCIA EXATA");
    assertThat(resistencia.path("estadoVerificacaoEstrutural").asText())
        .isEqualTo("NAO_VERIFICADO");
    assertThat(resistencia.path("valor").decimalValue()).isPositive();
    BigDecimal esbeltez =
        new BigDecimal("2.8").divide(espessuraAdotada, 12, java.math.RoundingMode.HALF_UP);
    BigDecimal cargaPrisma = new BigDecimal(material.equals("BLOCO_CERAMICO") ? "21.70" : "67.30");
    BigDecimal comprimentoBloco =
        new BigDecimal(material.equals("BLOCO_CERAMICO") ? "0.19" : "0.39");
    BigDecimal fpk =
        cargaPrisma.divide(
            new BigDecimal("0.09").multiply(comprimentoBloco).multiply(new BigDecimal("1000")),
            12,
            java.math.RoundingMode.HALF_UP);
    BigDecimal resistenciaBruta =
        fpk.multiply(new BigDecimal("0.70"))
            .multiply(espessuraAdotada)
            .multiply(new BigDecimal("1000"));
    BigDecimal limiteEsperado =
        esbeltez.compareTo(new BigDecimal("30")) <= 0
            ? resistenciaBruta
                .multiply(
                    BigDecimal.ONE.subtract(
                        esbeltez
                            .divide(new BigDecimal("40"), 12, java.math.RoundingMode.HALF_UP)
                            .pow(3)))
                .divide(new BigDecimal("3"), 4, java.math.RoundingMode.HALF_UP)
            : resistenciaBruta;
    assertThat(resistencia.path("valor").decimalValue())
        .isCloseTo(limiteEsperado, org.assertj.core.data.Offset.offset(new BigDecimal("0.001")));
    assertThat(resistencia.path("memoriaCalculo").asText())
        .contains("Espessura da parede " + espessuraAdotada + " m");
    assertThat(resistencia.path("confiabilidadeRegra").asText())
        .isEqualTo(
            esbeltez.compareTo(new BigDecimal("30")) <= 0
                ? "ESTIMATIVA PARAMETRICA"
                : "REFERENCIA BRUTA FORA DA FAIXA DE ESBELTEZ");
    BigDecimal pesoNosPaineis = BigDecimal.ZERO;
    for (int indice = 0; indice < 2; indice++) {
      JsonNode painel = analise.path("distribuicaoEstrutural").path("paineis").get(indice);
      JsonNode viga = painel.path("resultadoViga");
      JsonNode parcelaParede = null;
      for (JsonNode parcela : viga.path("parcelasCarga"))
        if ("PAREDE".equals(parcela.path("codigo").asText())) parcelaParede = parcela;
      assertThat(parcelaParede)
          .as("O peso remanescente da parede deve chegar a cada painel")
          .isNotNull();
      BigDecimal areaPainel = indice == 0 ? new BigDecimal("9.76") : new BigDecimal("7.87");
      BigDecimal acaoPainel =
          pesoPorArea
              .multiply(areaPainel)
              .divide(new BigDecimal("4"), 8, java.math.RoundingMode.HALF_UP);
      assertThat(parcelaParede.path("valor").decimalValue()).isEqualByComparingTo(acaoPainel);
      pesoNosPaineis =
          pesoNosPaineis.add(
              parcelaParede.path("valor").decimalValue().multiply(new BigDecimal("4")));
      assertThat(viga.path("largura").decimalValue()).isEqualByComparingTo(larguraViga);
      assertThat(viga.path("resistenciaFlexao").path("momentoResistenteKNm").decimalValue())
          .isGreaterThanOrEqualTo(
              viga.path("resistenciaFlexao").path("momentoSolicitanteKNm").decimalValue());
      assertThat(viga.path("limiteCargaLaje").path("limiteResistenteKN").decimalValue())
          .isGreaterThanOrEqualTo(
              viga.path("limiteCargaLaje").path("cargaSolicitanteKN").decimalValue());
    }
    assertThat(pesoNosPaineis).isEqualByComparingTo(pesoPorArea.multiply(new BigDecimal("17.63")));
    for (JsonNode pilar : analise.path("distribuicaoEstrutural").path("pilares")) {
      JsonNode calculo = pilar.path("resultadoPilar");
      assertThat(calculo.path("menorDimensao").decimalValue())
          .isEqualByComparingTo(menorDimensaoPilar);
      assertThat(calculo.path("limiteCarga").path("limiteResistenteKN").decimalValue())
          .isGreaterThanOrEqualTo(
              calculo.path("limiteCarga").path("cargaSolicitanteKN").decimalValue());
    }
  }

  private JsonNode regra(JsonNode analise, String codigo) {
    for (JsonNode regra : analise.path("resultadosRegrasTecnicas"))
      if (codigo.equals(regra.path("codigoRegra").asText())) return regra;
    throw new AssertionError("Regra ausente: " + codigo);
  }
}
