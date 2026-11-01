package io.github.ralfdomingues.structify.service.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class AnalisadorAlvenariaTest {
  private final AnalisadorAlvenaria analisador = new AnalisadorAlvenaria();

  @Test
  void calculaEstimativaDeAlvenariaSemVaos() {
    var resultado =
        analisador.analisar(
            new Parede(bd("4"), bd("3"), bd("0.09")),
            List.of(),
            Material.BLOCO_CERAMICO,
            bd("12"),
            bd("0.09"));

    assertThat(resultado.elementos()).isEmpty();
    assertThat(resultado.estimativa().unidade()).isEqualTo("un");
    assertThat(resultado.estimativa().quantidade()).isEqualByComparingTo("336");
    assertThat(resultado.estimativa().espessuraReferenciaMetros()).isEqualByComparingTo("0.09");
    assertThat(resultado.estimativa().memoriaCalculo())
        .contains(
            "Espessura informada 9 cm",
            "referência de quantitativo 9 cm",
            "composição 87503",
            "p. 183");
    assertThat(resultado.estimativa().componentes()).hasSize(2);
    var blocos = resultado.estimativa().componentes().get(0);
    assertThat(blocos.componente()).contains("Blocos cerâmicos 9 x 19 x 19 cm");
    assertThat(blocos.quantidade()).isEqualByComparingTo("336");
    assertThat(blocos.unidade()).isEqualTo("un");
    assertThat(blocos.memoriaCalculo())
        .contains("27.9300 un/m²", "335.1600 un", "arredondado para cima", "composição 87503");
    var argamassa = resultado.estimativa().componentes().get(1);
    assertThat(argamassa.componente()).isEqualTo("Argamassa de assentamento 1:2:8");
    assertThat(argamassa.quantidade()).isEqualByComparingTo("117.6");
    assertThat(argamassa.unidade()).isEqualTo("L");
    assertThat(argamassa.memoriaCalculo()).contains("0.1176 m³ totais", "117.6 L", "0.0098 m³/m²");
    assertThat(resultado.estimativa().aviso()).isBlank();
  }

  private BigDecimal bd(String valor) {
    return new BigDecimal(valor);
  }
}
