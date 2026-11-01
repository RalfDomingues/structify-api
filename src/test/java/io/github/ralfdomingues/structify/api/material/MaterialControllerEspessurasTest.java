package io.github.ralfdomingues.structify.api.material;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ralfdomingues.structify.service.material.MaterialService;
import org.junit.jupiter.api.Test;

class MaterialControllerEspessurasTest {
  @Test
  void deveFornecerUmaListaUnicaDeEspessurasParaCadaSistemaDeAlvenaria() {
    var materiais = new MaterialController(new MaterialService()).listar();

    assertThat(materiais.getFirst().espessurasReferenciaMetros())
        .containsExactly(
            new java.math.BigDecimal("0.09"),
            new java.math.BigDecimal("0.115"),
            new java.math.BigDecimal("0.14"));
    assertThat(materiais.get(1).espessurasReferenciaMetros())
        .containsExactly(
            new java.math.BigDecimal("0.09"),
            new java.math.BigDecimal("0.14"),
            new java.math.BigDecimal("0.19"));
    assertThat(materiais.get(2).espessurasReferenciaMetros()).isEmpty();
  }
}
