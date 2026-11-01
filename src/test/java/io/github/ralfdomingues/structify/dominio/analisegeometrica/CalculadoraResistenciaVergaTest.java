package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CalculadoraResistenciaVergaTest {
  private final CalculadoraResistenciaVerga calculadora = new CalculadoraResistenciaVerga();

  @Test
  void deveCalcularCargaESeuLimiteComPerfilFixoIndependenteDaSolicitacao() {
    var baixa =
        calculadora.calcular(
            new BigDecimal("1.00"),
            new BigDecimal("0.10"),
            new BigDecimal("0.10"),
            new BigDecimal("1.00"));
    var alta =
        calculadora.calcular(
            new BigDecimal("1.00"),
            new BigDecimal("0.10"),
            new BigDecimal("0.10"),
            new BigDecimal("5.00"));

    // Peso próprio no vão = 0,25 kN; solicitação = 1,35 × 0,25 + 1,50 × 1,00.
    assertThat(baixa.cargaSolicitanteKN()).isEqualByComparingTo("1.83750");
    assertThat(baixa.limiteResistenteKN())
        .isCloseTo(
            new BigDecimal("14.24467430"),
            org.assertj.core.data.Offset.offset(new BigDecimal("0.00000002")));
    assertThat(alta.limiteResistenteKN()).isEqualByComparingTo(baixa.limiteResistenteKN());
    assertThat(alta.cargaSolicitanteKN()).isGreaterThan(baixa.cargaSolicitanteKN());
    assertThat(baixa.capacidadeSuficiente()).isTrue();
  }

  @Test
  void deveReprovarQuandoCargaDaAlvenariaUltrapassaOLimite() {
    var resultado =
        calculadora.calcular(
            new BigDecimal("1"),
            new BigDecimal("0.10"),
            new BigDecimal("0.10"),
            new BigDecimal("10"));
    assertThat(resultado.capacidadeSuficiente()).isFalse();
  }

  @Test
  void classificaCargaDaAlvenariaAbaixoNaIgualdadeEAcimaDoLimiteResistente() {
    // Para o vão de 1 m, o peso próprio é 0,25 kN e a solicitação é
    // 1,35 × 0,25 + 1,50 × carga característica da alvenaria.
    // O limite resistente da seção de 0,10 × 0,10 m é 14,2446742968 kN.
    var abaixo =
        calculadora.calcular(
            new BigDecimal("1"),
            new BigDecimal("0.10"),
            new BigDecimal("0.10"),
            new BigDecimal("9.2714495212"));
    var igualdade =
        calculadora.calcular(
            new BigDecimal("1"),
            new BigDecimal("0.10"),
            new BigDecimal("0.10"),
            new BigDecimal("9.2714495312"));
    var acima =
        calculadora.calcular(
            new BigDecimal("1"),
            new BigDecimal("0.10"),
            new BigDecimal("0.10"),
            new BigDecimal("9.2714495412"));

    assertThat(abaixo.cargaSolicitanteKN()).isLessThan(abaixo.limiteResistenteKN());
    assertThat(abaixo.capacidadeSuficiente()).isTrue();
    assertThat(igualdade.cargaSolicitanteKN()).isEqualByComparingTo(igualdade.limiteResistenteKN());
    assertThat(igualdade.capacidadeSuficiente()).isTrue();
    assertThat(acima.cargaSolicitanteKN()).isGreaterThan(acima.limiteResistenteKN());
    assertThat(acima.capacidadeSuficiente()).isFalse();
  }

  @Test
  void deveInformarDadosInsuficientesQuandoPerfilNaoCouberNaAltura() {
    var resultado =
        calculadora.calcular(
            new BigDecimal("1"), new BigDecimal("0.10"), new BigDecimal("0.02"), BigDecimal.ZERO);
    assertThat(resultado.estado()).isEqualTo("DADOS_INSUFICIENTES");
    assertThat(resultado.limiteResistenteKN()).isNull();
  }

  @Test
  void deveRejeitarVaoGeometriaOuCargaInvalida() {
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    BigDecimal.ZERO,
                    new BigDecimal("0.10"),
                    new BigDecimal("0.10"),
                    BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("1"),
                    new BigDecimal("0.10"),
                    new BigDecimal("0.10"),
                    new BigDecimal("-1")))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    null, new BigDecimal("0.10"), new BigDecimal("0.10"), BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("1"), null, new BigDecimal("0.10"), BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("1"), new BigDecimal("0.10"), null, BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("1"), new BigDecimal("0.10"), new BigDecimal("0.10"), null))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("1"), BigDecimal.ZERO, new BigDecimal("0.10"), BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Largura deve ser positivo");
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("1"),
                    new BigDecimal("-0.01"),
                    new BigDecimal("0.10"),
                    BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Largura deve ser positivo");
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("1"), new BigDecimal("0.10"), BigDecimal.ZERO, BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Altura deve ser positivo");
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("1"),
                    new BigDecimal("0.10"),
                    new BigDecimal("-0.01"),
                    BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Altura deve ser positivo");
  }

  @Test
  void contravergaUsaVaoHipoteticoEIndicaQuandoNaoCabeOuNaoAtende() {
    var curta =
        calculadora.calcularContraverga(
            new BigDecimal("1"), new BigDecimal("0.10"), new BigDecimal("0.10"));
    var longa =
        calculadora.calcularContraverga(
            new BigDecimal("20"), new BigDecimal("0.10"), new BigDecimal("0.10"));
    var semAltura =
        calculadora.calcularContraverga(
            new BigDecimal("1"), new BigDecimal("0.10"), new BigDecimal("0.02"));
    var semDuctilidade =
        calculadora.calcular(
            new BigDecimal("1"), new BigDecimal("0.09"), new BigDecimal("0.03"), BigDecimal.ZERO);

    assertThat(curta.cargaSolicitanteKN()).isEqualByComparingTo("0.35");
    assertThat(curta.estado()).isEqualTo("CALCULADO_COMPARAVEL");
    assertThat(curta.capacidadeSuficiente()).isTrue();
    assertThat(curta.limitacoes()).contains("apoio contínuo inferior");
    assertThat(longa.capacidadeSuficiente()).isFalse();
    assertThat(semAltura.estado()).isEqualTo("DADOS_INSUFICIENTES");
    assertThat(semAltura.cargaSolicitanteKN()).isNull();
    assertThat(semDuctilidade.estado()).isEqualTo("DADOS_INSUFICIENTES");
  }
}
