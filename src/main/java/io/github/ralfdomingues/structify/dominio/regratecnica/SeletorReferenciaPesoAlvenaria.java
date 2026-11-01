package io.github.ralfdomingues.structify.dominio.regratecnica;

import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Map;

/** Seleciona o peso por área publicado mais próximo para material e espessura. */
final class SeletorReferenciaPesoAlvenaria {
  private static final Map<ChaveCarga, BigDecimal> PESOS_POR_AREA =
      Map.ofEntries(
          Map.entry(
              new ChaveCarga(Material.BLOCO_CERAMICO, new BigDecimal("0.09")),
              new BigDecimal("0.7")),
          Map.entry(
              new ChaveCarga(Material.BLOCO_CERAMICO, new BigDecimal("0.115")),
              new BigDecimal("0.9")),
          Map.entry(
              new ChaveCarga(Material.BLOCO_CERAMICO, new BigDecimal("0.14")),
              new BigDecimal("1.1")),
          Map.entry(
              new ChaveCarga(Material.BLOCO_CERAMICO, new BigDecimal("0.19")),
              new BigDecimal("1.4")),
          Map.entry(
              new ChaveCarga(Material.BLOCO_CONCRETO, new BigDecimal("0.065")),
              new BigDecimal("1.0")),
          Map.entry(
              new ChaveCarga(Material.BLOCO_CONCRETO, new BigDecimal("0.09")),
              new BigDecimal("1.1")),
          Map.entry(
              new ChaveCarga(Material.BLOCO_CONCRETO, new BigDecimal("0.115")),
              new BigDecimal("1.3")),
          Map.entry(
              new ChaveCarga(Material.BLOCO_CONCRETO, new BigDecimal("0.14")),
              new BigDecimal("1.4")),
          Map.entry(
              new ChaveCarga(Material.BLOCO_CONCRETO, new BigDecimal("0.19")),
              new BigDecimal("1.8")));

  ReferenciaPesoAlvenaria selecionar(Material material, BigDecimal espessura) {
    return PESOS_POR_AREA.entrySet().stream()
        .filter(entry -> entry.getKey().material() == material)
        .map(
            entry ->
                new ReferenciaPesoAlvenaria(
                    entry.getKey().espessura(),
                    entry.getValue(),
                    entry.getKey().espessura().subtract(espessura).abs()))
        .sorted(
            Comparator.comparing(ReferenciaPesoAlvenaria::diferenca)
                .thenComparing(ReferenciaPesoAlvenaria::espessura, Comparator.reverseOrder()))
        .findFirst()
        .orElse(null);
  }

  private record ChaveCarga(Material material, BigDecimal espessura) {}
}
