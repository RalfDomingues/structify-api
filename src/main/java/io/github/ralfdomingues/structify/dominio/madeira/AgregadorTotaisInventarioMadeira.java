package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.util.List;

/** Soma volume e peso próprio das peças do inventário. */
final class AgregadorTotaisInventarioMadeira {
  Totais calcular(List<InventarioEstruturaMadeira.Peca> pecas) {
    BigDecimal volume =
        pecas.stream()
            .map(InventarioEstruturaMadeira.Peca::volume)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal peso =
        pecas.stream()
            .map(InventarioEstruturaMadeira.Peca::pesoProprio)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    return new Totais(volume, peso);
  }

  record Totais(BigDecimal volume, BigDecimal peso) {}
}
