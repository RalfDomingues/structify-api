package io.github.ralfdomingues.structify.api.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.service.analisegeometrica.AnaliseGeometricaService;
import io.github.ralfdomingues.structify.service.analisegeometrica.ComandoAnaliseGeometrica;
import io.github.ralfdomingues.structify.service.analisegeometrica.ResultadoCasoUsoAnaliseGeometrica;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class AnaliseGeometricaLoteControllerTest {
  @Test
  void mantémOrdemEDadosDeErroPorParedeSemCancelarAsDemais() {
    var resultado =
        new ResultadoAnaliseGeometrica(
            BigDecimal.ONE,
            BigDecimal.ONE,
            BigDecimal.ONE,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ONE,
            "fixture",
            null,
            List.of());
    var casoUso = new ResultadoCasoUsoAnaliseGeometrica(resultado, null);
    var servico =
        new AnaliseGeometricaService() {
          @Override
          public ResultadoCasoUsoAnaliseGeometrica executar(ComandoAnaliseGeometrica comando) {
            if (comando.codigoMaterial().equals("INVALIDO"))
              throw new AnaliseGeometricaInvalidaException("geometria inválida");
            return casoUso;
          }
        };
    var controller = new AnaliseGeometricaController(servico);

    var resposta =
        controller.analisarLote(
            new AnaliseGeometricaLoteRequest(
                List.of(requisicao("BLOCO_CERAMICO"), requisicao("INVALIDO"))));

    assertThat(resposta.resultados()).hasSize(2);
    assertThat(resposta.resultados().get(0).status()).isEqualTo(200);
    assertThat(resposta.resultados().get(0).resultado().areaLiquida())
        .isEqualByComparingTo(BigDecimal.ONE);
    assertThat(resposta.resultados().get(1).status()).isEqualTo(400);
    assertThat(resposta.resultados().get(1).mensagem()).isEqualTo("geometria inválida");
  }

  private static AnaliseGeometricaRequest requisicao(String material) {
    return new AnaliseGeometricaRequest(
        BigDecimal.valueOf(4),
        BigDecimal.valueOf(3),
        BigDecimal.valueOf(0.1),
        material,
        List.of(),
        null,
        null,
        null,
        List.of());
  }
}
