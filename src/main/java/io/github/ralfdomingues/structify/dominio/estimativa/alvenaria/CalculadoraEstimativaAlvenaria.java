package io.github.ralfdomingues.structify.dominio.estimativa.alvenaria;

import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;

/** Estima os componentes controlados por área nas vedações de alvenaria. */
public final class CalculadoraEstimativaAlvenaria {
  private final MontadorEstimativaAlvenariaSinapi montador =
      new MontadorEstimativaAlvenariaSinapi();

  public EstimativaMaterial estimar(
      BigDecimal areaLiquida, BigDecimal espessura, boolean comVaos, Material material) {
    return estimar(areaLiquida, BigDecimal.ZERO, espessura, comVaos, material);
  }

  public EstimativaMaterial estimar(
      BigDecimal areaLiquida,
      BigDecimal areaElementosLocais,
      BigDecimal espessura,
      boolean comVaos,
      Material material) {
    return estimar(areaLiquida, areaElementosLocais, espessura, comVaos, material, espessura);
  }

  public EstimativaMaterial estimar(
      BigDecimal areaLiquida,
      BigDecimal areaElementosLocais,
      BigDecimal espessura,
      boolean comVaos,
      Material material,
      BigDecimal espessuraInformada) {
    BigDecimal areaAlvenaria = areaLiquida.subtract(areaElementosLocais).max(BigDecimal.ZERO);
    ComposicaoAlvenariaSinapi composicao =
        ComposicaoAlvenariaSinapi.selecionar(material, areaAlvenaria, comVaos, espessura);
    return montador.montar(
        areaLiquida,
        areaElementosLocais,
        areaAlvenaria,
        espessura,
        espessuraInformada,
        material,
        composicao);
  }
}
