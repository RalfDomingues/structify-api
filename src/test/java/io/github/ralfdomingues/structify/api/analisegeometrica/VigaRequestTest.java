package io.github.ralfdomingues.structify.api.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class VigaRequestTest {
  @ParameterizedTest(name = "possui dados de laje quando {0} está informado")
  @MethodSource("requestsComDadosDeLaje")
  void identificaCadaCampoQueCaracterizaDadosDeLaje(String campo, VigaRequest request) {
    assertThat(request.possuiDadosLaje()).isTrue();
  }

  static Stream<Arguments> requestsComDadosDeLaje() {
    return Stream.of(
        Arguments.of("carga da laje", request(valor("4"), null, null, null, null, null)),
        Arguments.of("área de influência", request(null, valor("12"), null, null, null, null)),
        Arguments.of("vão da laje", request(null, null, valor("3"), null, null, null)),
        Arguments.of("espessura da laje", request(null, null, null, valor("0.1"), null, null)),
        Arguments.of("tipo de uso", request(null, null, null, null, "RESIDENCIAL_GERAL", null)),
        Arguments.of(
            "sobrecarga personalizada", request(null, null, null, null, null, valor("2"))));
  }

  @Test
  void naoConsideraCargaAdicionalLinearComoDadoDeLaje() {
    VigaRequest request =
        new VigaRequest(null, null, null, null, null, null, null, null, valor("1.5"), "PAREDE");

    assertThat(request.possuiDadosLaje()).isFalse();
  }

  @Test
  void retornaFalsoQuandoNenhumDadoDeLajeEstaInformado() {
    assertThat(request(null, null, null, null, null, null).possuiDadosLaje()).isFalse();
  }

  private static VigaRequest request(
      BigDecimal cargaLajePorArea,
      BigDecimal areaInfluenciaLaje,
      BigDecimal vaoLaje,
      BigDecimal espessuraLaje,
      String tipoUsoLaje,
      BigDecimal sobrecargaPersonalizadaLaje) {
    return new VigaRequest(
        null,
        null,
        cargaLajePorArea,
        areaInfluenciaLaje,
        vaoLaje,
        espessuraLaje,
        tipoUsoLaje,
        sobrecargaPersonalizadaLaje,
        null,
        null);
  }

  private static BigDecimal valor(String valor) {
    return new BigDecimal(valor);
  }
}
