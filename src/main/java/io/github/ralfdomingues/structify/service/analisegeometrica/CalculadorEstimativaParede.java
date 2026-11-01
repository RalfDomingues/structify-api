package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.CalculadoraEstimativaMadeira;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.material.SistemaConstrutivo;
import java.math.BigDecimal;
import java.util.List;

/** Seleciona e executa o cálculo de estimativa correspondente ao sistema construtivo. */
final class CalculadorEstimativaParede {
  private final AnalisadorAlvenaria analisadorAlvenaria = new AnalisadorAlvenaria();
  private final CalculadoraEstimativaMadeira calculadoraEstimativaMadeira =
      new CalculadoraEstimativaMadeira();

  Resultado calcular(
      Parede parede,
      List<Abertura> aberturas,
      Material material,
      BigDecimal areaLiquida,
      BigDecimal espessura,
      BigDecimal espessuraInformada) {
    if (material.sistemaConstrutivo() == SistemaConstrutivo.ALVENARIA) {
      var resultadoAlvenaria =
          analisadorAlvenaria.analisar(
              parede, aberturas, material, areaLiquida, espessura, espessuraInformada);
      return new Resultado(resultadoAlvenaria.elementos(), resultadoAlvenaria.estimativa());
    }
    return new Resultado(
        List.of(), calculadoraEstimativaMadeira.estimar(parede, aberturas, material));
  }

  record Resultado(List<ElementoVao> elementos, EstimativaMaterial estimativa) {}
}
