package io.github.ralfdomingues.structify.dominio.estimativa.madeira;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.util.List;

/** Aplica o perfil de tábuas e mata-juntas à geometria informada da parede. */
public final class CalculadoraEstimativaMadeira {
  private final ComposicaoMadeiraTradicional composicao = new ComposicaoMadeiraTradicional();

  public EstimativaMaterial estimar(Parede parede, List<Abertura> aberturas, Material material) {
    return composicao.estimar(parede, aberturas, material);
  }

  public EstimativaMaterial estimar(
      Parede parede,
      Material material,
      InventarioVedacaoMadeira.Resultado inventario,
      String complementoMemoria) {
    return composicao.estimar(parede, material, inventario, complementoMemoria);
  }
}
