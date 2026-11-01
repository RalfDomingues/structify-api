package io.github.ralfdomingues.structify.dominio.madeira;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CalculadoraResistenciaFlexaoMadeiraTest {
  private final CalculadoraResistenciaFlexaoMadeira calculadora =
      new CalculadoraResistenciaFlexaoMadeira();

  @Test
  void deveReproduzirOraculoIndependenteDaSecaoRetangularC14() {
    var resultado =
        calculadora.calcular(
            new BigDecimal("0.06"),
            new BigDecimal("0.16"),
            new BigDecimal("2.5035936"),
            BigDecimal.ZERO);

    // W = 0,06 × 0,16² / 6 = 0,000256 m³.
    // fm,d = 14 × 0,70 × 0,70 / 1,4 = 4,9 MPa; MRd = 4,9 × 0,000256 × 1000.
    assertThat(resultado.moduloResistenteM3()).isEqualByComparingTo("0.0002560000");
    assertThat(resultado.resistenciaCalculoMPa()).isEqualByComparingTo("4.9000000000");
    assertThat(resultado.momentoSolicitanteKNm()).isEqualByComparingTo("3.2546716800");
    assertThat(resultado.momentoResistenteKNm()).isEqualByComparingTo("1.2544000000");
    assertThat(resultado.secaoAtende()).isFalse();
    assertThat(resultado.limitacoes()).contains("nao observado");
  }

  @Test
  void deveAumentarResistenciaComAlturaMantendoPerfilEBase() {
    var baixa =
        calculadora.calcular(
            new BigDecimal("0.06"), new BigDecimal("0.16"), BigDecimal.ZERO, BigDecimal.ZERO);
    var alta =
        calculadora.calcular(
            new BigDecimal("0.06"), new BigDecimal("0.32"), BigDecimal.ZERO, BigDecimal.ZERO);

    assertThat(alta.momentoResistenteKNm())
        .isEqualByComparingTo(baixa.momentoResistenteKNm().multiply(new BigDecimal("4")));
  }

  @Test
  void deveCompararCargaEquivalenteSemAlterarOLimiteQuandoMudaASolicitacao() {
    var baixa =
        calculadora.calcular(
            new BigDecimal("0.06"),
            new BigDecimal("0.16"),
            new BigDecimal("0.2"),
            BigDecimal.ZERO,
            new BigDecimal("4"));
    var alta =
        calculadora.calcular(
            new BigDecimal("0.06"),
            new BigDecimal("0.16"),
            new BigDecimal("2"),
            BigDecimal.ZERO,
            new BigDecimal("4"));

    assertThat(baixa.cargaSolicitanteEquivalenteKN()).isEqualByComparingTo("0.5200000000");
    assertThat(baixa.limiteCargaEquivalenteKN()).isEqualByComparingTo("2.5088000000");
    assertThat(baixa.secaoAtende()).isTrue();
    assertThat(alta.secaoAtende()).isFalse();
    assertThat(alta.limiteCargaEquivalenteKN())
        .isEqualByComparingTo(baixa.limiteCargaEquivalenteKN());
  }

  @Test
  void deveClassificarFlexaoAbaixoNaIgualdadeEAcimaDoLimiteCalculadoIndependentemente() {
    // MRd = (14 × 0,70 × 0,70 / 1,4) × (0,06 × 0,16² / 6) × 1000 = 1,2544 kN·m.
    // Com somente momento variável, Mq,k = Md / 1,4.
    var abaixo =
        calculadora.calcular(
            new BigDecimal("0.06"),
            new BigDecimal("0.16"),
            BigDecimal.ZERO,
            new BigDecimal("0.895999"));
    var igualdade =
        calculadora.calcular(
            new BigDecimal("0.06"),
            new BigDecimal("0.16"),
            BigDecimal.ZERO,
            new BigDecimal("0.896"));
    var acima =
        calculadora.calcular(
            new BigDecimal("0.06"),
            new BigDecimal("0.16"),
            BigDecimal.ZERO,
            new BigDecimal("0.896001"));

    assertThat(abaixo.momentoResistenteKNm()).isEqualByComparingTo("1.2544000000");
    assertThat(abaixo.secaoAtende()).isTrue();
    assertThat(igualdade.momentoSolicitanteKNm()).isEqualByComparingTo("1.2544");
    assertThat(igualdade.secaoAtende()).isTrue();
    assertThat(acima.secaoAtende()).isFalse();
  }

  @Test
  void deveRejeitarGeometriaMomentoOuVaoInvalido() {
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    BigDecimal.ZERO, new BigDecimal("0.16"), BigDecimal.ZERO, BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("0.06"),
                    new BigDecimal("0.16"),
                    new BigDecimal("-1"),
                    BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("0.06"),
                    new BigDecimal("0.16"),
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
