package io.github.ralfdomingues.structify.dominio.madeira;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CalculadoraPisoMadeiraTest {
  private final CalculadoraPisoMadeira calculadora = new CalculadoraPisoMadeira();

  @Test
  void estimaFlexaoDaFaixaDeAssoalhoPorMetroNoEspacamentoMaximoDosBarrotes() {
    var faixa = calcularComUso("RESIDENCIAL_GERAL", null).solicitacaoAssoalho();

    // Faixa de 1 m, vão de 0,50 m, espessura de 25 mm; qG = 0,025 × 5,3955.
    // Md = 1,3 × (qG × L²/8) + 1,4 × (1,5 × L²/8) = 0,0711048047 kN·m.
    assertThat(faixa.momentoPermanenteCaracteristico()).isEqualByComparingTo("0.004215234375");
    assertThat(faixa.momentoVariavelCaracteristico()).isEqualByComparingTo("0.0468750000");
    assertThat(faixa.resistenciaFlexao().momentoSolicitanteKNm())
        .isEqualByComparingTo("0.0711048046875");
    assertThat(faixa.resistenciaFlexao().momentoResistenteKNm())
        .isEqualByComparingTo("0.5104168300000");
    assertThat(faixa.resistenciaFlexao().secaoAtende()).isTrue();
  }

  @Test
  void deveManterReacaoExternaNoExtremoFinalQuandoHaApoioIntermediario() {
    var resultado = calcular(List.of(new BigDecimal("2")));

    assertThat(resultado.barrotes())
        .hasSize(4)
        .allSatisfy(
            barrote -> {
              assertThat(barrote.trechos()).hasSize(2);
              assertThat(barrote.reacaoApoioExterno())
                  .isEqualByComparingTo(barrote.trechos().getLast().solicitacao().reacaoApoioB());
            });
    assertThat(resultado.posicoesApoios())
        .containsExactly(BigDecimal.ZERO, new BigDecimal("2"), new BigDecimal("4"));
  }

  @Test
  void deveConservarCargaEntreTodosOsApoiosComMultiplosTrechos() {
    var resultado = calcular(List.of(new BigDecimal("1"), new BigDecimal("3")));
    BigDecimal reacoes =
        resultado.reacoesPorApoio().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal reacoesPermanentes =
        resultado.reacoesPermanentesPorApoio().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal reacoesVariaveis =
        resultado.reacoesVariaveisPorApoio().stream().reduce(BigDecimal.ZERO, BigDecimal::add);

    // Assoalho: 8 m² × 0,025 m × 5,3955 kN/m³ = 1,0791 kN.
    // Barrotes: 4 × 4 m × 0,08 m × 0,20 m × 5,3955 kN/m³ = 1,381248 kN.
    // Uso: 8 m² × 1,5 kN/m² = 12 kN. Reações de cada vão biapoiado somam a carga do vão.
    assertThat(reacoesPermanentes).isEqualByComparingTo("2.460348");
    assertThat(reacoesVariaveis).isEqualByComparingTo("12.0");
    assertThat(reacoes).isEqualByComparingTo("14.460348");
    assertThat(resultado.pesoBarrotesTotal())
        .isEqualByComparingTo(resultado.volumeBarrotes().multiply(new BigDecimal("5.3955")));
  }

  @Test
  void aumentaAlturaDeCadaBarroteQuandoAFlexaoDaSecaoInicialNaoAtende() {
    var resultado =
        calculadora.calcular(
            new BigDecimal("8"),
            new BigDecimal("6"),
            new BigDecimal("0.025"),
            "RESIDENCIAL_GERAL",
            null,
            List.of(BigDecimal.ZERO, new BigDecimal("8")));

    assertThat(resultado.barrotes()).hasSize(16);
    assertThat(resultado.barrotes())
        .allSatisfy(
            barrote -> {
              assertThat(barrote.solicitacao().largura()).isEqualByComparingTo("0.08");
              assertThat(barrote.solicitacao().altura()).isEqualByComparingTo("0.30");
              assertThat(barrote.trechos())
                  .allSatisfy(
                      trecho ->
                          assertThat(trecho.solicitacao().resistenciaFlexao().secaoAtende())
                              .isTrue());
            });
    assertThat(resultado.volumeBarrotes()).isGreaterThan(new BigDecimal("0.768"));
  }

  @Test
  void deveRejeitarApoiosRepetidosOuForaDoVao() {
    assertThatThrownBy(() -> calcular(List.of(new BigDecimal("2"), new BigDecimal("2"))))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("crescentes e internos");
    assertThatThrownBy(() -> calcular(List.of(new BigDecimal("4"))))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("crescentes e internos");
    assertThatThrownBy(() -> calcular(List.of(BigDecimal.ZERO)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("crescentes e internos");
    assertThatThrownBy(() -> calcular(java.util.Arrays.asList((BigDecimal) null)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("crescentes e internos");
  }

  @Test
  void selecionaSobrecargasResidenciaisConformeTabelaEPermiteUsoSemCategoria() {
    assertThat(calcularComUso("RESIDENCIAL_GERAL", null).sobrecargaUsoPorArea())
        .isEqualByComparingTo("1.5");
    assertThat(calcularComUso("SERVICO_LAVANDERIA", null).sobrecargaUsoPorArea())
        .isEqualByComparingTo("2.0");
    assertThat(calcularComUso("VARANDA", null).sobrecargaUsoPorArea()).isEqualByComparingTo("2.5");
    assertThat(calcularComUso("RESIDENCIAL_GERAL", new BigDecimal("99")).sobrecargaUsoPorArea())
        .isEqualByComparingTo("1.5");
    assertThat(calcularComUso(null, null).sobrecargaUsoPorArea()).isEqualByComparingTo("0");
  }

  @Test
  void validaTipoPersonalizadoDimensoesESobrecarga() {
    assertThat(calcularComUso("PERSONALIZADO", new BigDecimal("0.75")).sobrecargaUsoPorArea())
        .isEqualByComparingTo("0.75");
    assertThat(calcularComUso("PERSONALIZADO", BigDecimal.ZERO).sobrecargaUsoPorArea())
        .isEqualByComparingTo("0");
    assertThatThrownBy(() -> calcularComUso("USO_DESCONHECIDO", null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Informe um tipo de uso válido e sua sobrecarga não negativa");
    assertThatThrownBy(() -> calcularComUso("PERSONALIZADO", null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Informe um tipo de uso válido e sua sobrecarga não negativa");
    assertThatThrownBy(() -> calcularComUso("PERSONALIZADO", new BigDecimal("-0.01")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Informe um tipo de uso válido e sua sobrecarga não negativa");

    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    null,
                    new BigDecimal("4"),
                    new BigDecimal("0.025"),
                    "RESIDENCIAL_GERAL",
                    null,
                    List.of(BigDecimal.ZERO, new BigDecimal("2"))))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Comprimento, profundidade e espessura do piso devem ser positivos");
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("2"),
                    BigDecimal.ZERO,
                    new BigDecimal("0.025"),
                    "RESIDENCIAL_GERAL",
                    null,
                    List.of(BigDecimal.ZERO, new BigDecimal("2"))))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Comprimento, profundidade e espessura do piso devem ser positivos");
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("2"),
                    new BigDecimal("4"),
                    null,
                    "RESIDENCIAL_GERAL",
                    null,
                    List.of(BigDecimal.ZERO, new BigDecimal("2"))))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Comprimento, profundidade e espessura do piso devem ser positivos");
    rejeitaDimensoes(bd("0"), bd("4"), bd("0.025"));
    rejeitaDimensoes(bd("-0.01"), bd("4"), bd("0.025"));
    rejeitaDimensoes(bd("2"), bd("0"), bd("0.025"));
    rejeitaDimensoes(bd("2"), bd("-0.01"), bd("0.025"));
    rejeitaDimensoes(bd("2"), bd("4"), bd("0"));
    rejeitaDimensoes(bd("2"), bd("4"), bd("-0.001"));
  }

  private CalculadoraPisoMadeira.Resultado calcular(List<BigDecimal> apoios) {
    return calculadora.calcular(
        new BigDecimal("2"),
        new BigDecimal("4"),
        new BigDecimal("0.025"),
        "RESIDENCIAL_GERAL",
        null,
        List.of(BigDecimal.ZERO, new BigDecimal("2")),
        apoios);
  }

  private CalculadoraPisoMadeira.Resultado calcularComUso(String tipo, BigDecimal sobrecarga) {
    return calculadora.calcular(
        new BigDecimal("2"),
        new BigDecimal("4"),
        new BigDecimal("0.025"),
        tipo,
        sobrecarga,
        List.of(BigDecimal.ZERO, new BigDecimal("2")));
  }

  private void rejeitaDimensoes(
      BigDecimal comprimento, BigDecimal profundidade, BigDecimal espessura) {
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    comprimento,
                    profundidade,
                    espessura,
                    "RESIDENCIAL_GERAL",
                    null,
                    List.of(BigDecimal.ZERO, new BigDecimal("2"))))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Comprimento, profundidade e espessura do piso devem ser positivos");
  }

  private BigDecimal bd(String valor) {
    return new BigDecimal(valor);
  }
}
