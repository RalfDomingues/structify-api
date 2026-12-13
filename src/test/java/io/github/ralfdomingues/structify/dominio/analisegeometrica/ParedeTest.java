package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class ParedeTest {

  @Test
  void deveCalcularAreaDaParede() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.15"));

    BigDecimal area = parede.calcularArea();

    assertThat(area).isEqualByComparingTo("12.00");
  }

  @Test
  void deveCalcularVolumeDaParede() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.15"));

    BigDecimal volume = parede.calcularVolume();

    assertThat(volume).isEqualByComparingTo("1.80");
  }

  @Test
  void deveCalcularAreaTotalDePortasEJanelas() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.15"));
    List<Abertura> aberturas =
        List.of(
            new Abertura(TipoAbertura.PORTA, new BigDecimal("0.80"), new BigDecimal("2.10"), 1),
            new Abertura(TipoAbertura.JANELA, new BigDecimal("1.20"), new BigDecimal("1.00"), 2));

    assertThat(parede.calcularAreaPortas(aberturas)).isEqualByComparingTo("1.6800");
    assertThat(parede.calcularAreaJanelas(aberturas)).isEqualByComparingTo("2.4000");
    assertThat(parede.calcularAreaAberturas(aberturas)).isEqualByComparingTo("4.0800");
  }

  @Test
  void deveCalcularAreaLiquidaEVolumeLiquido() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.15"));
    List<Abertura> aberturas =
        List.of(
            new Abertura(TipoAbertura.PORTA, new BigDecimal("0.80"), new BigDecimal("2.10"), 1),
            new Abertura(TipoAbertura.JANELA, new BigDecimal("1.20"), new BigDecimal("1.00"), 2));

    assertThat(parede.calcularAreaLiquida(aberturas)).isEqualByComparingTo("7.9200");
    assertThat(parede.calcularVolumeLiquido(aberturas)).isEqualByComparingTo("1.188000");
  }

  @Test
  void devePreservarAreaEVolumeQuandoNaoHaAberturas() {
    Parede parede =
        new Parede(new BigDecimal("5.00"), new BigDecimal("2.80"), new BigDecimal("0.14"));

    assertThat(parede.calcularAreaAberturas(List.of())).isEqualByComparingTo(BigDecimal.ZERO);
    assertThat(parede.calcularAreaLiquida(List.of())).isEqualByComparingTo(parede.calcularArea());
    assertThat(parede.calcularVolumeLiquido(List.of()))
        .isEqualByComparingTo(parede.calcularVolume());
  }

  @Test
  void deveRespeitarIdentidadesDeDecomposicaoDasAreas() {
    Parede parede =
        new Parede(new BigDecimal("6.00"), new BigDecimal("3.00"), new BigDecimal("0.12"));
    List<Abertura> aberturas =
        List.of(
            new Abertura(TipoAbertura.PORTA, new BigDecimal("0.90"), new BigDecimal("2.10"), 2),
            new Abertura(TipoAbertura.JANELA, new BigDecimal("1.50"), new BigDecimal("1.20"), 1));

    BigDecimal areaPortas = parede.calcularAreaPortas(aberturas);
    BigDecimal areaJanelas = parede.calcularAreaJanelas(aberturas);
    BigDecimal areaAberturas = parede.calcularAreaAberturas(aberturas);
    BigDecimal areaLiquida = parede.calcularAreaLiquida(aberturas);

    assertThat(areaPortas.add(areaJanelas)).isEqualByComparingTo(areaAberturas);
    assertThat(areaLiquida.add(areaAberturas)).isEqualByComparingTo(parede.calcularArea());
  }

  @Test
  void deveManterVolumeProporcionalAEspessura() {
    Parede paredeFina =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.10"));
    Parede paredeComEspessuraDobrada =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.20"));

    assertThat(paredeComEspessuraDobrada.calcularVolume())
        .isEqualByComparingTo(paredeFina.calcularVolume().multiply(new BigDecimal("2")));
  }

  @Test
  void deveRejeitarAberturaMaiorQueAParede() {
    Parede parede =
        new Parede(new BigDecimal("1.00"), new BigDecimal("1.00"), new BigDecimal("0.13"));

    assertThatThrownBy(
            () ->
                parede.validarEncaixeAberturas(
                    List.of(
                        new Abertura(
                            TipoAbertura.JANELA,
                            new BigDecimal("2.00"),
                            new BigDecimal("0.80"),
                            1))))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("A largura de uma abertura não pode ser maior que o comprimento da parede");

    assertThatThrownBy(
            () ->
                parede.validarEncaixeAberturas(
                    List.of(
                        new Abertura(
                            TipoAbertura.PORTA,
                            new BigDecimal("0.80"),
                            new BigDecimal("2.00"),
                            1))))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("A altura de uma abertura não pode ser maior que a altura da parede");
  }

  @Test
  void deveRejeitarAberturasQueNaoCabemLadoALado() {
    Parede parede =
        new Parede(new BigDecimal("1.00"), new BigDecimal("2.50"), new BigDecimal("0.13"));
    List<Abertura> aberturas =
        List.of(
            new Abertura(TipoAbertura.PORTA, new BigDecimal("0.80"), new BigDecimal("2.10"), 1),
            new Abertura(TipoAbertura.JANELA, new BigDecimal("0.50"), new BigDecimal("1.00"), 1));

    assertThatThrownBy(() -> parede.validarEncaixeAberturas(aberturas))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage(
            "As aberturas entram em conflito: a soma das larguras não pode ser maior que o comprimento da parede");
  }

  @Test
  void deveValidarLimitesEIntersecaoDasAberturasPosicionadas() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.13"));
    Abertura porta =
        new Abertura(
            TipoAbertura.PORTA,
            new BigDecimal("1.00"),
            new BigDecimal("2.10"),
            1,
            new BigDecimal("2.00"),
            BigDecimal.ZERO);
    Abertura janelaAcima =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.00"),
            new BigDecimal("0.60"),
            1,
            new BigDecimal("2.00"),
            new BigDecimal("2.15"));

    parede.validarEncaixeAberturas(List.of(porta, janelaAcima));

    Abertura janelaSobreposta =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.00"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("2.00"),
            new BigDecimal("1.50"));
    assertThatThrownBy(() -> parede.validarEncaixeAberturas(List.of(porta, janelaSobreposta)))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("As aberturas posicionadas devem manter pelo menos 5 cm entre si");
  }

  @Test
  void deveRejeitarAberturaPosicionadaForaDosLimitesDaParede() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.13"));
    Abertura porta =
        new Abertura(
            TipoAbertura.PORTA,
            new BigDecimal("1.00"),
            new BigDecimal("2.10"),
            1,
            new BigDecimal("3.75"),
            BigDecimal.ZERO);

    assertThatThrownBy(() -> parede.validarEncaixeAberturas(List.of(porta)))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage(
            "A abertura deve manter 5 cm das laterais e do topo da parede; janelas também devem manter 5 cm do piso");
  }

  @Test
  void deveRejeitarAberturaSemReservaMinimaAcimaDoVao() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.13"));
    Abertura janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.00"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("2.00"),
            new BigDecimal("1.81"));

    assertThatThrownBy(() -> parede.validarEncaixeAberturas(List.of(janela)))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("A abertura deve manter pelo menos 20 cm de parede acima do vão");
  }

  @Test
  void deveExigirInstanciaIndividualParaAberturaPosicionada() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.13"));
    Abertura portas =
        new Abertura(
            TipoAbertura.PORTA,
            new BigDecimal("0.80"),
            new BigDecimal("2.10"),
            2,
            new BigDecimal("1.00"),
            BigDecimal.ZERO);

    assertThatThrownBy(() -> parede.validarEncaixeAberturas(List.of(portas)))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("Aberturas posicionadas devem ser enviadas como instâncias individuais");
  }

  @Test
  void deveExigirDistanciaAoPisoParaJanelaPosicionada() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.13"));
    Abertura janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.00"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("1.00"),
            null);

    assertThatThrownBy(() -> parede.validarEncaixeAberturas(List.of(janela)))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("A distância da janela ao piso é obrigatória para analisar sua posição");
  }

  @Test
  void devePermitirAberturasNoAfastamentoOperacionalMinimo() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.13"));
    Abertura porta =
        new Abertura(
            TipoAbertura.PORTA,
            new BigDecimal("1.00"),
            new BigDecimal("2.10"),
            1,
            new BigDecimal("0.55"),
            BigDecimal.ZERO);
    Abertura janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.00"),
            new BigDecimal("0.90"),
            1,
            new BigDecimal("1.60"),
            new BigDecimal("1.90"));

    parede.validarEncaixeAberturas(List.of(porta, janela));
  }

  @Test
  void deveRejeitarJanelaSemAfastamentoDoPiso() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.13"));
    Abertura janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.00"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("2.00"),
            new BigDecimal("0.04"));

    assertThatThrownBy(() -> parede.validarEncaixeAberturas(List.of(janela)))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("janelas também devem manter 5 cm do piso");
  }

  @Test
  void deveValidarVariasAberturasProximasComoInstanciasIndependentes() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.13"));
    List<Abertura> aberturas =
        List.of(
            new Abertura(
                TipoAbertura.PORTA,
                new BigDecimal("0.80"),
                new BigDecimal("2.10"),
                1,
                new BigDecimal("0.45"),
                BigDecimal.ZERO),
            new Abertura(
                TipoAbertura.JANELA,
                new BigDecimal("0.80"),
                new BigDecimal("0.80"),
                1,
                new BigDecimal("1.30"),
                new BigDecimal("1.00")),
            new Abertura(
                TipoAbertura.JANELA,
                new BigDecimal("0.80"),
                new BigDecimal("0.80"),
                1,
                new BigDecimal("2.15"),
                new BigDecimal("1.00")));

    parede.validarEncaixeAberturas(aberturas);

    assertThat(parede.calcularAreaAberturas(aberturas)).isEqualByComparingTo("2.9600");
  }

  @Test
  void trataLarguraDeUmMetroECinquentaComoInclusivaSomenteComElementoLocal() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.15"));
    Abertura noLimite = portaPosicionada("1.50", "0.75");
    Abertura acimaDoLimite = portaPosicionada("1.500001", "0.7500005");

    assertThatCode(() -> parede.validarEncaixeAberturas(List.of(noLimite), true))
        .doesNotThrowAnyException();
    assertThatThrownBy(() -> parede.validarEncaixeAberturas(List.of(noLimite), false))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("manter 5 cm das laterais");
    assertThatThrownBy(() -> parede.validarEncaixeAberturas(List.of(acimaDoLimite), true))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("manter 5 cm das laterais");
  }

  @Test
  void conflitoEntreAberturasUsaToleranciaZeroAteUmMetroECinquenta() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.15"));
    Abertura primeira = portaPosicionada("1.50", "1.00");
    Abertura apenasTocando = portaPosicionada("1.50", "2.50");
    Abertura sobreposta = portaPosicionada("1.50", "2.49");

    assertThatCode(() -> parede.validarEncaixeAberturas(List.of(primeira, apenasTocando), true))
        .doesNotThrowAnyException();
    assertThatThrownBy(() -> parede.validarEncaixeAberturas(List.of(primeira, sobreposta), true))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("As zonas técnicas das aberturas não podem se sobrepor");
  }

  @Test
  void aberturasAcimaDeUmMetroECinquentaMantemAfastamentoDeCincoCentimetros() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.15"));
    Abertura primeira = portaPosicionada("1.500001", "1.00");
    Abertura gapQuatroCentimetros = portaPosicionada("1.500001", "2.540001");
    Abertura gapCincoCentimetros = portaPosicionada("1.500001", "2.550001");

    assertThatThrownBy(
            () -> parede.validarEncaixeAberturas(List.of(primeira, gapQuatroCentimetros), true))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("As aberturas posicionadas devem manter pelo menos 5 cm entre si");
    assertThatCode(
            () -> parede.validarEncaixeAberturas(List.of(primeira, gapCincoCentimetros), true))
        .doesNotThrowAnyException();
  }

  private Abertura portaPosicionada(String largura, String centro) {
    return new Abertura(
        TipoAbertura.PORTA,
        new BigDecimal(largura),
        new BigDecimal("2.10"),
        1,
        new BigDecimal(centro),
        BigDecimal.ZERO);
  }
}
