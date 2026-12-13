package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CalculadoraElementosVaoTest {

  private final CalculadoraElementosVao calculadora = new CalculadoraElementosVao();

  @Test
  void deveGerarVergaEContravergaParaJanela() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.09"));
    Abertura janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.20"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("2.00"),
            new BigDecimal("0.90"));

    List<ElementoVao> elementos = calculadora.calcular(parede, List.of(janela));

    assertThat(elementos).hasSize(2);
    assertThat(elementos)
        .extracting(ElementoVao::tipoElemento)
        .containsExactly(TipoElementoVao.VERGA, TipoElementoVao.CONTRAVERGA);
    assertThat(elementos.getFirst().comprimento()).isEqualByComparingTo("1.60");
    assertThat(elementos.getLast().comprimento()).isEqualByComparingTo("2.00");
    assertThat(elementos).extracting(ElementoVao::quantidadePecas).containsExactly(1, 1);
    assertThat(elementos.getFirst().espessuraAdotada()).isEqualByComparingTo("0.10");
    assertThat(elementos).allMatch(ElementoVao::aplicavel).allMatch(ElementoVao::cabeNaParede);
  }

  @Test
  void deveRepresentarDuasContravergasAcimaDeUmMetroEVinte() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.14"));
    Abertura janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.21"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("2.00"),
            new BigDecimal("0.90"));

    List<ElementoVao> elementos = calculadora.calcular(parede, List.of(janela));

    assertThat(elementos.getLast().quantidadePecas()).isEqualTo(2);
    assertThat(elementos.getLast().comprimento()).isEqualByComparingTo("2.01");
    assertThat(elementos.getLast().memoriaCalculo()).contains("Duas peças pré-fabricadas");
  }

  @Test
  void deveGerarSomenteVergaParaPorta() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.14"));
    Abertura porta =
        new Abertura(
            TipoAbertura.PORTA,
            new BigDecimal("0.90"),
            new BigDecimal("2.10"),
            1,
            new BigDecimal("2.00"),
            BigDecimal.ZERO);

    List<ElementoVao> elementos = calculadora.calcular(parede, List.of(porta));

    assertThat(elementos)
        .singleElement()
        .satisfies(
            verga -> {
              assertThat(verga.tipoElemento()).isEqualTo(TipoElementoVao.VERGA);
              assertThat(verga.espessuraAdotada()).isEqualByComparingTo("0.15");
            });
  }

  @Test
  void deveSinalizarQuandoElementoNaoCabeOuVaoExcedeFaixaControlada() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.19"));
    Abertura janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.60"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("2.00"),
            new BigDecimal("0.50"));

    List<ElementoVao> elementos = calculadora.calcular(parede, List.of(janela));

    assertThat(elementos).allMatch(elemento -> !elemento.aplicavel());
    assertThat(elementos)
        .extracting(ElementoVao::estadoVerificacaoEstrutural)
        .containsOnly("NAO_SE_APLICA");
    assertThat(elementos).allMatch(ElementoVao::cabeNaParede);
    assertThat(elementos.getFirst().espessuraAdotada()).isEqualByComparingTo("0.20");
  }

  @Test
  void deveSepararEncaixeGeometricoDaAplicabilidadeDoVao() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.19"));
    Abertura janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.20"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("0.15"),
            new BigDecimal("0.50"));

    List<ElementoVao> elementos = calculadora.calcular(parede, List.of(janela));

    assertThat(elementos).allMatch(ElementoVao::aplicavel);
    assertThat(elementos).allMatch(elemento -> !elemento.cabeNaParede());
    assertThat(elementos)
        .extracting(ElementoVao::estadoVerificacaoEstrutural)
        .containsOnly("NAO_VERIFICADO");
  }
}
