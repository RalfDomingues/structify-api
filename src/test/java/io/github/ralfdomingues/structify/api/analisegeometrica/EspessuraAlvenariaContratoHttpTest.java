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

/** Contrato ponta a ponta do valor canônico entre geometria, SINAPI e resposta HTTP. */
class EspessuraAlvenariaContratoHttpTest {
  private final MockMvc api =
      MockMvcBuilders.standaloneSetup(
              new AnaliseGeometricaController(new AnaliseGeometricaService()))
          .build();
  private final ObjectMapper json = new ObjectMapper();

  @ParameterizedTest(name = "espessura informada {0} m usa {1} m e composição {2}")
  @CsvSource({
    "0.04, 0.09, 87503, 336, 1.08, 117.6, true",
    "0.09, 0.09, 87503, 336, 1.08, 117.6, false",
    "0.115, 0.115, 01.PARE.ALVE.030/01, 336, 1.38, 150.0, false",
    "0.1275, 0.14, 87509, 671, 1.68, 162.0, true",
    "0.13, 0.14, 87509, 671, 1.68, 162.0, true",
    "0.14, 0.14, 87509, 671, 1.68, 162.0, false",
    "0.20, 0.14, 87509, 671, 1.68, 162.0, true"
  })
  void respostaHttpMantemGeometriaQuantitativoComposicaoEAvisoCoerentes(
      String informada,
      String canonica,
      String codigoComposicao,
      String blocos,
      String volume,
      String argamassaLitros,
      boolean aproximada)
      throws Exception {
    String corpo =
        """
			{"comprimento":4,"altura":3,"espessura":%s,"codigoMaterial":"BLOCO_CERAMICO"}
			"""
            .formatted(informada);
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
    JsonNode estimativa = analise.path("estimativaMaterial");

    assertThat(analise.path("areaLiquida").decimalValue()).isEqualByComparingTo("12");
    assertThat(analise.path("volume").decimalValue()).isEqualByComparingTo(volume);
    assertThat(analise.path("volume").decimalValue())
        .isEqualByComparingTo(
            analise.path("areaLiquida").decimalValue().multiply(new BigDecimal(canonica)));
    assertThat(estimativa.path("espessuraReferenciaMetros").decimalValue())
        .isEqualByComparingTo(canonica);
    assertThat(estimativa.path("quantidade").decimalValue()).isEqualByComparingTo(blocos);
    assertThat(estimativa.path("memoriaCalculo").asText())
        .contains(
            codigoComposicao,
            "Espessura informada "
                + new BigDecimal(informada)
                    .multiply(new BigDecimal("100"))
                    .stripTrailingZeros()
                    .toPlainString()
                    .replace('.', ',')
                + " cm");
    assertThat(estimativa.path("componentes").get(0).path("quantidade").decimalValue())
        .isEqualByComparingTo(blocos);
    assertThat(estimativa.path("componentes").get(1).path("quantidade").decimalValue())
        .isEqualByComparingTo(argamassaLitros);
    if (aproximada) {
      assertThat(estimativa.path("aviso").asText())
          .contains(
              new BigDecimal(informada)
                      .multiply(new BigDecimal("100"))
                      .stripTrailingZeros()
                      .toPlainString()
                      .replace('.', ',')
                  + " cm",
              new BigDecimal(canonica)
                      .multiply(new BigDecimal("100"))
                      .stripTrailingZeros()
                      .toPlainString()
                      .replace('.', ',')
                  + " cm",
              "foge das espessuras construtivas");
    } else {
      assertThat(estimativa.path("aviso").asText()).isBlank();
    }
  }
}
