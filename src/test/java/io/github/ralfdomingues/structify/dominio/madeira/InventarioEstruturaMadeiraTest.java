package io.github.ralfdomingues.structify.dominio.madeira;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class InventarioEstruturaMadeiraTest {
  private static final InventarioEstruturaMadeira.Parametros PARAMETROS =
      new InventarioEstruturaMadeira.Parametros(
          new BigDecimal("0.06"),
          new BigDecimal("0.16"),
          new BigDecimal("0.12"),
          new BigDecimal("0.12"),
          new BigDecimal("5.3955"));

  @Test
  void deveInventariarBaldramesFrechaisEPilaresSemDuplicarVedacao() {
    var resultado =
        InventarioEstruturaMadeira.calcular(
            new BigDecimal("8.00"), new BigDecimal("3.00"), 2, PARAMETROS);

    assertThat(resultado.pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.BALDRAME)).hasSize(2);
    assertThat(resultado.pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.FRECHAL)).hasSize(2);
    assertThat(resultado.pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.PILAR)).hasSize(3);
    assertThat(resultado.pecas())
        .allSatisfy(
            peca -> {
              assertThat(peca.volume()).isPositive();
              assertThat(peca.pesoProprio()).isPositive();
            });
    assertThat(resultado.volumeTotal()).isEqualByComparingTo("0.2832");
    assertThat(resultado.pesoProprioTotal()).isEqualByComparingTo("1.52800560");
    assertThat(resultado.limitacoes()).contains("sem verificacao resistente");
  }

  @Test
  void deveConservarComprimentoDasVigasSegmentadas() {
    var resultado =
        InventarioEstruturaMadeira.calcular(
            new BigDecimal("10.00"), new BigDecimal("3.00"), 3, PARAMETROS);

    for (var tipo :
        new InventarioEstruturaMadeira.TipoPeca[] {
          InventarioEstruturaMadeira.TipoPeca.BALDRAME, InventarioEstruturaMadeira.TipoPeca.FRECHAL
        }) {
      assertThat(
              resultado.pecasDoTipo(tipo).stream()
                  .map(InventarioEstruturaMadeira.Peca::comprimento)
                  .reduce(BigDecimal.ZERO, BigDecimal::add))
          .isEqualByComparingTo("10.00");
    }
  }

  @Test
  void deveUsarEixosReaisDaDistribuicaoSemUniformizarOsVaos() {
    var resultado =
        InventarioEstruturaMadeira.calcular(
            List.of(BigDecimal.ZERO, new BigDecimal("3.00"), new BigDecimal("8.00")),
            new BigDecimal("3.00"),
            PARAMETROS);

    assertThat(resultado.pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.BALDRAME))
        .extracting(InventarioEstruturaMadeira.Peca::comprimento)
        .containsExactly(new BigDecimal("3.00"), new BigDecimal("5.00"));
    assertThat(resultado.pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.PILAR))
        .extracting(InventarioEstruturaMadeira.Peca::inicioHorizontal)
        .containsExactly(BigDecimal.ZERO, new BigDecimal("3.00"), new BigDecimal("8.00"));
    assertThat(resultado.volumeTotal()).isEqualByComparingTo("0.2832");
  }

  @Test
  void deveRejeitarEixosSobrepostos() {
    assertThatThrownBy(
            () ->
                InventarioEstruturaMadeira.calcular(
                    List.of(BigDecimal.ZERO, new BigDecimal("3.00"), new BigDecimal("3.00")),
                    new BigDecimal("3.00"),
                    PARAMETROS))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("estritamente crescentes");
  }

  @Test
  void deveRejeitarParametrosGeometricosInvalidos() {
    assertThatThrownBy(
            () ->
                InventarioEstruturaMadeira.calcular(
                    BigDecimal.ZERO, new BigDecimal("3.00"), 1, PARAMETROS))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Comprimento deve ser positivo");

    assertThatThrownBy(
            () ->
                InventarioEstruturaMadeira.calcular(
                    new BigDecimal("8.00"), new BigDecimal("3.00"), 0, PARAMETROS))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Quantidade de paineis deve ser positiva");
  }
}
