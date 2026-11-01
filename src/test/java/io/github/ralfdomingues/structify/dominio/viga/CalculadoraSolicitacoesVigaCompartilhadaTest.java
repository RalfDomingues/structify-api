package io.github.ralfdomingues.structify.dominio.viga;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CalculadoraSolicitacoesVigaCompartilhadaTest {
  private final CalculadoraSolicitacoesVigaCompartilhada calculadora =
      new CalculadoraSolicitacoesVigaCompartilhada();

  @Test
  void deveCalcularReacoesEMomentoDeCargaUniforme() {
    var resultado = calcular("4", List.of(trecho("0", "4", "10", "10", "0", "0"))).total();

    assertThat(resultado.cargaTotal()).isEqualByComparingTo("40");
    assertThat(resultado.reacaoA()).isEqualByComparingTo("20");
    assertThat(resultado.reacaoB()).isEqualByComparingTo("20");
    assertThat(resultado.momentoMaximo()).isEqualByComparingTo("20");
    assertThat(resultado.cortanteMaximo()).isEqualByComparingTo("20");
  }

  @Test
  void deveIntegrarPerfilTriangularEConservarEquilibrio() {
    var resultado = calcular("4", List.of(trecho("0", "4", "0", "10", "0", "0"))).total();

    assertThat(resultado.cargaTotal()).isEqualByComparingTo("20");
    assertThat(resultado.reacaoA())
        .isCloseTo(
            new BigDecimal("6.666666666666666667"),
            org.assertj.core.api.Assertions.within(new BigDecimal("0.000000000001")));
    assertThat(resultado.reacaoB())
        .isCloseTo(
            new BigDecimal("13.333333333333333333"),
            org.assertj.core.api.Assertions.within(new BigDecimal("0.000000000001")));
    assertThat(resultado.reacaoA().add(resultado.reacaoB()))
        .isCloseTo(
            resultado.cargaTotal(),
            org.assertj.core.api.Assertions.within(new BigDecimal("0.000000000001")));
    assertThat(resultado.momentoMaximo())
        .isCloseTo(
            new BigDecimal("10.264004785593345"),
            org.assertj.core.api.Assertions.within(new BigDecimal("0.000001")));
  }

  @Test
  void deveIntegrarPerfilTrapezoidalEmTrechosContinuos() {
    var resultado =
        calcular(
                "4",
                List.of(
                    trecho("0", "2", "0", "10", "0", "0"), trecho("2", "4", "10", "10", "0", "0")))
            .total();

    assertThat(resultado.cargaTotal()).isEqualByComparingTo("30");
    assertThat(resultado.reacaoA())
        .isCloseTo(
            new BigDecimal("11.666666666666666667"),
            org.assertj.core.api.Assertions.within(new BigDecimal("0.000000000001")));
    assertThat(resultado.reacaoB())
        .isCloseTo(
            new BigDecimal("18.333333333333333333"),
            org.assertj.core.api.Assertions.within(new BigDecimal("0.000000000001")));
    // O cortante zera em x = 13/6 m, já no trecho uniforme. Integrando o
    // triângulo e o retângulo em torno dessa seção, Mmax = 605/36 kN·m.
    assertThat(resultado.momentoMaximo())
        .isCloseTo(
            new BigDecimal("16.805555555556"),
            org.assertj.core.api.Assertions.within(new BigDecimal("0.000000000001")));
    assertThat(resultado.cortanteMaximo())
        .isCloseTo(
            new BigDecimal("18.333333333333333333"),
            org.assertj.core.api.Assertions.within(new BigDecimal("0.000000000001")));
  }

  @Test
  void deveMaximizarACombinacaoDeCalculoNaMesmaPosicaoDoTramo() {
    // O peso próprio é 3,5 kN/m; as outras ações permanentes e variáveis se compensam.
    // qd = 1,35 × 3,5 + 1,50 × 20 = 34,725 kN/m em todo o vão.
    var resultado = calcular("4", List.of(trecho("0", "4", "23.5", "3.5", "0", "20")));

    assertThat(resultado.resistenciaFlexao().momentoSolicitanteKNm())
        .isCloseTo(
            new BigDecimal("69.45"),
            org.assertj.core.api.Assertions.within(new BigDecimal("0.000001")));
  }

  @Test
  void deveCompararVigaCurtaELongaSobMesmaSecaoECarga() {
    var curto = calcular("2", List.of(trecho("0", "2", "10", "10", "2", "2")));
    var longo = calcular("4", List.of(trecho("0", "4", "10", "10", "2", "2")));

    assertThat(longo.resistenciaFlexao().momentoSolicitanteKNm())
        .isEqualByComparingTo(
            curto.resistenciaFlexao().momentoSolicitanteKNm().multiply(new BigDecimal("4")));
    assertThat(longo.resistenciaFlexao().momentoResistenteKNm())
        .isEqualByComparingTo(curto.resistenciaFlexao().momentoResistenteKNm());
  }

  @Test
  void deveRecalcularLimiteQuandoSecaoDaVigaMuda() {
    var trechos = List.of(trecho("0", "4", "10", "10", "2", "2"));
    var secoes =
        calculadora.calcular(
            List.of(
                new CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo(
                    "estreita",
                    new BigDecimal("4"),
                    new BigDecimal("0.20"),
                    new BigDecimal("0.30"),
                    new BigDecimal("25"),
                    trechos),
                new CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo(
                    "larga",
                    new BigDecimal("4"),
                    new BigDecimal("0.35"),
                    new BigDecimal("0.50"),
                    new BigDecimal("25"),
                    trechos)));

    assertThat(secoes.get(1).resistenciaFlexao().momentoResistenteKNm())
        .isGreaterThan(secoes.get(0).resistenciaFlexao().momentoResistenteKNm());
    assertThat(secoes.get(0).resistenciaFlexao().momentoSolicitanteKNm())
        .isNotEqualByComparingTo(secoes.get(1).resistenciaFlexao().momentoSolicitanteKNm());
  }

  @Test
  void deveDistinguirPerfilInsuficienteDeClasseDeConcretoNaoCalculavel() {
    var sobrecarregado = calcular("4", List.of(trecho("0", "4", "100", "100", "80", "80")));
    var classeNaoSuportada =
        calculadora
            .calcular(
                List.of(
                    new CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo(
                        "viga",
                        new BigDecimal("4"),
                        new BigDecimal("0.35"),
                        new BigDecimal("0.40"),
                        new BigDecimal("27"),
                        List.of(trecho("0", "4", "10", "10", "0", "0")))))
            .getFirst();

    assertThat(sobrecarregado.resistenciaFlexao().estado()).isEqualTo("CALCULADO_COMPARAVEL");
    assertThat(sobrecarregado.resistenciaFlexao().secaoAtende()).isFalse();
    assertThat(classeNaoSuportada.resistenciaFlexao().estado()).isEqualTo("DADOS_INSUFICIENTES");
    assertThat(classeNaoSuportada.resistenciaFlexao().momentoResistenteKNm()).isNull();
  }

  @Test
  void deveRejeitarPerfilComLacunaOuCargaNegativa() {
    assertThatThrownBy(
            () ->
                calcular(
                    "4",
                    List.of(
                        trecho("0", "1", "1", "1", "0", "0"),
                        trecho("1.1", "4", "1", "1", "0", "0"))))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("contínuos");
    assertThatThrownBy(() -> calcular("4", List.of(trecho("0", "4", "-1", "0", "0", "0"))))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("não podem ser negativas");
  }

  @Test
  void deveValidarEntradaTramoEPerfilCompleto() {
    assertThatThrownBy(() -> calculadora.calcular(null))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("ao menos um tramo");
    assertThatThrownBy(() -> calculadora.calcular(List.of()))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("ao menos um tramo");
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    java.util.Arrays.asList(
                        (CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo) null)))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("Identificador");
    assertThatThrownBy(() -> calcularEntrada(null, "4", List.of()))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("Identificador");
    assertThatThrownBy(() -> calcularEntrada(" ", "4", List.of()))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("Identificador");
    assertThatThrownBy(() -> calcularEntrada("viga", null, List.of()))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("Comprimento");
    assertThatThrownBy(() -> calcularEntrada("viga", "0", List.of()))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("Comprimento");
    assertThatThrownBy(() -> calcularEntrada("viga", "4", null))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("perfil de carga");
    assertThatThrownBy(() -> calcularEntrada("viga", "4", List.of()))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("perfil de carga");
    assertThatThrownBy(
            () ->
                calcularEntrada(
                    "viga",
                    "4",
                    java.util.Arrays.asList(
                        (CalculadoraSolicitacoesVigaCompartilhada.TrechoCarga) null)))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("posições e ações completas");
    assertThatThrownBy(
            () ->
                calcularEntrada(
                    "viga",
                    "4",
                    List.of(
                        new CalculadoraSolicitacoesVigaCompartilhada.TrechoCarga(
                            BigDecimal.ZERO,
                            BigDecimal.ONE,
                            null,
                            BigDecimal.ZERO,
                            BigDecimal.ZERO,
                            BigDecimal.ZERO))))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("posições e ações completas");
    assertThatThrownBy(
            () ->
                calcularEntrada(
                    "viga",
                    "4",
                    List.of(
                        new CalculadoraSolicitacoesVigaCompartilhada.TrechoCarga(
                            BigDecimal.ZERO,
                            BigDecimal.ONE,
                            BigDecimal.ZERO,
                            BigDecimal.ZERO,
                            BigDecimal.ZERO,
                            null))))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("posições e ações completas");
    assertThatThrownBy(() -> calcular("4", List.of(trecho("0", "3", "1", "1", "0", "0"))))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("cobrir todo o comprimento");
  }

  @Test
  void deveValidarLimitesEValoresDoPerfilDeCarga() {
    assertThatThrownBy(() -> calcular("4", List.of(trecho("0", "0", "1", "1", "0", "0"))))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("contínuos");
    assertThatThrownBy(() -> calcular("4", List.of(trecho("0", "4", "0", "0", "-1", "0"))))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("não podem ser negativas");
    assertThatThrownBy(() -> calcular("4", List.of(trecho("0", "4", "0", "0", "0", "-1"))))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("não podem ser negativas");
    assertThatThrownBy(() -> calcular("4", List.of(trecho("0", "4", "0", "-1", "0", "0"))))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("não podem ser negativas");
  }

  @Test
  void deveRejeitarSecaoOuClasseDeConcretoNulaOuNaoPositiva() {
    var perfil = List.of(trecho("0", "4", "1", "1", "0", "0"));
    var esperado = "Informe seção e classe do concreto positivos para cada tramo";
    var entradasInvalidas =
        List.of(
            new CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo(
                "viga",
                new BigDecimal("4"),
                null,
                new BigDecimal("0.40"),
                new BigDecimal("25"),
                perfil),
            new CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo(
                "viga",
                new BigDecimal("4"),
                BigDecimal.ZERO,
                new BigDecimal("0.40"),
                new BigDecimal("25"),
                perfil),
            new CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo(
                "viga",
                new BigDecimal("4"),
                new BigDecimal("-0.01"),
                new BigDecimal("0.40"),
                new BigDecimal("25"),
                perfil),
            new CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo(
                "viga",
                new BigDecimal("4"),
                new BigDecimal("0.35"),
                null,
                new BigDecimal("25"),
                perfil),
            new CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo(
                "viga",
                new BigDecimal("4"),
                new BigDecimal("0.35"),
                BigDecimal.ZERO,
                new BigDecimal("25"),
                perfil),
            new CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo(
                "viga",
                new BigDecimal("4"),
                new BigDecimal("0.35"),
                new BigDecimal("-0.01"),
                new BigDecimal("25"),
                perfil),
            new CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo(
                "viga",
                new BigDecimal("4"),
                new BigDecimal("0.35"),
                new BigDecimal("0.40"),
                null,
                perfil),
            new CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo(
                "viga",
                new BigDecimal("4"),
                new BigDecimal("0.35"),
                new BigDecimal("0.40"),
                BigDecimal.ZERO,
                perfil),
            new CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo(
                "viga",
                new BigDecimal("4"),
                new BigDecimal("0.35"),
                new BigDecimal("0.40"),
                new BigDecimal("-1"),
                perfil));

    for (var entrada : entradasInvalidas) {
      assertThatThrownBy(() -> calculadora.calcular(List.of(entrada)))
          .isInstanceOf(AnaliseGeometricaInvalidaException.class)
          .hasMessage(esperado);
    }
  }

  private CalculadoraSolicitacoesVigaCompartilhada.ResultadoTramo calcular(
      String comprimento, List<CalculadoraSolicitacoesVigaCompartilhada.TrechoCarga> trechos) {
    return calculadora
        .calcular(
            List.of(
                new CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo(
                    "viga-teste",
                    new BigDecimal(comprimento),
                    new BigDecimal("0.35"),
                    new BigDecimal("0.40"),
                    new BigDecimal("25"),
                    trechos)))
        .getFirst();
  }

  private void calcularEntrada(
      String identificador,
      String comprimento,
      List<CalculadoraSolicitacoesVigaCompartilhada.TrechoCarga> trechos) {
    calculadora.calcular(
        List.of(
            new CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo(
                identificador,
                comprimento == null ? null : new BigDecimal(comprimento),
                new BigDecimal("0.35"),
                new BigDecimal("0.40"),
                new BigDecimal("25"),
                trechos)));
  }

  private CalculadoraSolicitacoesVigaCompartilhada.TrechoCarga trecho(
      String inicio,
      String fim,
      String permanenteInicio,
      String permanenteFim,
      String variavelInicio,
      String variavelFim) {
    return new CalculadoraSolicitacoesVigaCompartilhada.TrechoCarga(
        new BigDecimal(inicio),
        new BigDecimal(fim),
        new BigDecimal(permanenteInicio),
        new BigDecimal(permanenteFim),
        new BigDecimal(variavelInicio),
        new BigDecimal(variavelFim));
  }
}
