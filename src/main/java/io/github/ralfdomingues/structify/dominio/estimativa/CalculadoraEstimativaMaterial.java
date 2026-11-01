package io.github.ralfdomingues.structify.dominio.estimativa;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.estimativa.alvenaria.CalculadoraEstimativaAlvenaria;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.CalculadoraEstimativaMadeira;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.InventarioVedacaoMadeira;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.material.SistemaConstrutivo;
import java.math.BigDecimal;
import java.util.List;

/** Fachada de compatibilidade para os consumidores ainda não migrados. */
public class CalculadoraEstimativaMaterial {
  private final CalculadoraEstimativaAlvenaria alvenaria = new CalculadoraEstimativaAlvenaria();
  private final CalculadoraEstimativaMadeira madeira = new CalculadoraEstimativaMadeira();

  public EstimativaMaterial estimar(Parede parede, Material material) {
    if (material.sistemaConstrutivo() == SistemaConstrutivo.TABUA_E_MATA_JUNTA) {
      return madeira.estimar(parede, List.of(), material);
    }
    return alvenaria.estimar(parede.calcularArea(), parede.espessura(), false, material);
  }

  public EstimativaMaterial estimarMadeira(
      Parede parede, List<Abertura> aberturas, Material material) {
    return madeira.estimar(parede, aberturas, material);
  }

  public EstimativaMaterial estimarMadeira(
      Parede parede,
      Material material,
      InventarioVedacaoMadeira.Resultado inventario,
      String complementoMemoria) {
    return madeira.estimar(parede, material, inventario, complementoMemoria);
  }

  public EstimativaMaterial estimarAlvenaria(
      BigDecimal areaLiquida, BigDecimal espessura, boolean comVaos, Material material) {
    return alvenaria.estimar(areaLiquida, espessura, comVaos, material);
  }

  public EstimativaMaterial estimarAlvenaria(
      BigDecimal areaLiquida,
      BigDecimal areaElementosLocais,
      BigDecimal espessura,
      boolean comVaos,
      Material material) {
    return alvenaria.estimar(areaLiquida, areaElementosLocais, espessura, comVaos, material);
  }
}
