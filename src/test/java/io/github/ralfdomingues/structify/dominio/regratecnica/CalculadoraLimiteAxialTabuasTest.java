package io.github.ralfdomingues.structify.dominio.regratecnica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CalculadoraLimiteAxialTabuasTest {
  private final CalculadoraLimiteAxialTabuas calculadora = new CalculadoraLimiteAxialTabuas();

  @Test
  void variaComBitolaFisicaEAAlturaSemUsarProfundidadeDaEnvoltoria() {
    var base = calcular("2.8", "0.025");
    var tabuaMaisEspessa = calcular("2.8", "0.030");
    var paredeMaisAlta = calcular("3.5", "0.025");

    // Oráculo independente: Euler governa; Pcr é proporcional a t³/H².
    assertThat(base.limiteTeoricoKNPorM()).isBetween(bd("7.70"), bd("7.71"));
    assertThat(
            tabuaMaisEspessa.limiteTeoricoKNPorM().doubleValue()
                / base.limiteTeoricoKNPorM().doubleValue())
        .isCloseTo(Math.pow(30.0 / 25.0, 3.0), org.assertj.core.data.Offset.offset(0.0001));
    assertThat(
            paredeMaisAlta.limiteTeoricoKNPorM().doubleValue()
                / base.limiteTeoricoKNPorM().doubleValue())
        .isCloseTo(Math.pow(2.8 / 3.5, 2.0), org.assertj.core.data.Offset.offset(0.0001));
    assertThat(base.limiteSecaoKNPorM()).isEqualByComparingTo("400");
    assertThat(tabuaMaisEspessa.limiteSecaoKNPorM()).isEqualByComparingTo("480");
    var tabuaCurta = calcular("0.10", "0.025");
    assertThat(tabuaCurta.limiteTeoricoKNPorM()).isEqualByComparingTo("400");
    assertThat(tabuaCurta.limiteEulerKNPorM()).isGreaterThan(tabuaCurta.limiteSecaoKNPorM());
  }

  @Test
  void rejeitaDimensoesOuPropriedadesIncompletas() {
    assertThatIllegalArgumentException()
        .isThrownBy(() -> calculadora.calcular(null, bd("0.025"), bd("16"), bd("4.7")));
    assertThatIllegalArgumentException().isThrownBy(() -> calcular("0", "0.025"));
    assertThatIllegalArgumentException()
        .isThrownBy(() -> calculadora.calcular(bd("2.8"), null, bd("16"), bd("4.7")));
    assertThatIllegalArgumentException().isThrownBy(() -> calcular("2.8", "0"));
    assertThatIllegalArgumentException()
        .isThrownBy(() -> calculadora.calcular(bd("2.8"), bd("0.025"), null, bd("4.7")));
    assertThatIllegalArgumentException()
        .isThrownBy(() -> calculadora.calcular(bd("2.8"), bd("0.025"), bd("0"), bd("4.7")));
    assertThatIllegalArgumentException()
        .isThrownBy(() -> calculadora.calcular(bd("2.8"), bd("0.025"), bd("16"), null));
    assertThatIllegalArgumentException()
        .isThrownBy(() -> calculadora.calcular(bd("2.8"), bd("0.025"), bd("16"), bd("0")));
  }

  private CalculadoraLimiteAxialTabuas.Resultado calcular(String altura, String bitola) {
    return calculadora.calcular(bd(altura), bd(bitola), bd("16"), bd("4.7"));
  }

  private BigDecimal bd(String valor) {
    return new BigDecimal(valor);
  }
}
