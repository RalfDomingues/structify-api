package io.github.ralfdomingues.structify.dominio.madeira;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CalculadoraResistenciaCompressaoMadeiraTest {
  private final CalculadoraResistenciaCompressaoMadeira calculadora =
      new CalculadoraResistenciaCompressaoMadeira();

  @Test
  void deveCalcularLimiteAxialDaSecaoPeloPerfilInternoC14() {
    var resultado =
        calculadora.calcular(new BigDecimal("40"), new BigDecimal("0.10"), new BigDecimal("0.10"));

    // fc0,d = 16 × 0,70 × 0,70 / 1,4 = 5,6 MPa; NRd = 0,01 × 5,6 × 1000 = 56 kN.
    assertThat(resultado.limiteResistenteKN()).isEqualByComparingTo("56.0000000000");
    assertThat(resultado.capacidadeSuficiente()).isTrue();
    assertThat(resultado.limitacoes()).contains("Não verifica estabilidade");
  }

  @Test
  void deveReprovarQuandoCargaUltrapassaOLimiteDaSecao() {
    var resultado =
        calculadora.calcular(new BigDecimal("60"), new BigDecimal("0.10"), new BigDecimal("0.10"));

    assertThat(resultado.capacidadeSuficiente()).isFalse();
  }

  @Test
  void deveClassificarCompressaoAbaixoNaIgualdadeEAcimaDoLimiteDaSecao() {
    // fc0,d = 16 × 0,70 × 0,70 / 1,4 = 5,6 MPa; 0,10 × 0,10 m² × 5,6 MPa = 56 kN.
    var abaixo =
        calculadora.calcular(
            new BigDecimal("55.999999"), new BigDecimal("0.10"), new BigDecimal("0.10"));
    var igualdade =
        calculadora.calcular(new BigDecimal("56"), new BigDecimal("0.10"), new BigDecimal("0.10"));
    var acima =
        calculadora.calcular(
            new BigDecimal("56.000001"), new BigDecimal("0.10"), new BigDecimal("0.10"));

    assertThat(abaixo.limiteResistenteKN()).isEqualByComparingTo("56.0000000000");
    assertThat(abaixo.capacidadeSuficiente()).isTrue();
    assertThat(igualdade.capacidadeSuficiente()).isTrue();
    assertThat(acima.capacidadeSuficiente()).isFalse();
  }

  @Test
  void deveManterOLimiteIndependenteDaCargaAplicada() {
    var baixa =
        calculadora.calcular(new BigDecimal("10"), new BigDecimal("0.10"), new BigDecimal("0.10"));
    var alta =
        calculadora.calcular(new BigDecimal("60"), new BigDecimal("0.10"), new BigDecimal("0.10"));
    assertThat(alta.limiteResistenteKN()).isEqualByComparingTo(baixa.limiteResistenteKN());
  }

  @Test
  void deveRejeitarCargaNegativaOuSecaoNaoPositiva() {
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("-1"), new BigDecimal("0.10"), new BigDecimal("0.10")))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () -> calculadora.calcular(BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("0.10")))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
