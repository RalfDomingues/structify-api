package io.github.ralfdomingues.structify.dominio.regratecnica;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CalculadoraAcaoAlvenariaPorTrechoTest {
  private final CalculadoraAcaoAlvenariaPorTrecho calculadora =
      new CalculadoraAcaoAlvenariaPorTrecho();
  private final Parede parede = new Parede(bd("8"), bd("3"), bd("0.09"));

  @Test
  void reparteUmaAberturaQueCruzaADivisaDosPaineisSemPerderPeso() {
    List<Abertura> aberturas =
        List.of(new Abertura(TipoAbertura.JANELA, bd("2"), bd("1"), 1, bd("4"), bd("1")));
    BigDecimal primeira = calculadora.acaoMedia(parede, aberturas, bd("0.7"), bd("0"), bd("4"));
    BigDecimal segunda = calculadora.acaoMedia(parede, aberturas, bd("0.7"), bd("4"), bd("8"));
    assertThat(primeira).isEqualByComparingTo("1.925");
    assertThat(segunda).isEqualByComparingTo("1.925");
    assertThat(primeira.add(segunda).multiply(bd("4"))).isEqualByComparingTo("15.4");
  }

  @Test
  void aberturaPosicionadaAlteraSomenteOPainelOndeEsta() {
    List<Abertura> aberturas =
        List.of(new Abertura(TipoAbertura.JANELA, bd("2"), bd("1"), 1, bd("2"), bd("1")));
    assertThat(calculadora.acaoMedia(parede, aberturas, bd("0.7"), bd("0"), bd("4")))
        .isEqualByComparingTo("1.75");
    assertThat(calculadora.acaoMedia(parede, aberturas, bd("0.7"), bd("4"), bd("8")))
        .isEqualByComparingTo("2.1");
  }

  @Test
  void aberturasLegadasSemPosicaoPreservamOPesoTotalPorRateio() {
    List<Abertura> aberturas = List.of(new Abertura(TipoAbertura.JANELA, bd("1"), bd("1"), 2));
    assertThat(calculadora.areaLiquida(parede, aberturas, bd("0"), bd("4")))
        .isEqualByComparingTo("11");
    assertThat(calculadora.areaLiquida(parede, aberturas, bd("4"), bd("8")))
        .isEqualByComparingTo("11");
  }

  private BigDecimal bd(String valor) {
    return new BigDecimal(valor);
  }
}
