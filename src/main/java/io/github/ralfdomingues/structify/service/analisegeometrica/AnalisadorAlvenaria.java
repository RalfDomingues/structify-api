package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.CalculadoraElementosVao;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.alvenaria.CalculadoraEstimativaAlvenaria;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.util.List;

/** Calcula os resultados locais e de material próprios da alvenaria. */
final class AnalisadorAlvenaria {
  private final CalculadoraElementosVao calculadoraElementosVao = new CalculadoraElementosVao();
  private final CalculadoraEstimativaAlvenaria calculadoraEstimativaAlvenaria =
      new CalculadoraEstimativaAlvenaria();

  Resultado analisar(
      Parede parede,
      List<Abertura> aberturas,
      Material material,
      BigDecimal areaLiquida,
      BigDecimal espessura) {
    return analisar(parede, aberturas, material, areaLiquida, espessura, espessura);
  }

  Resultado analisar(
      Parede parede,
      List<Abertura> aberturas,
      Material material,
      BigDecimal areaLiquida,
      BigDecimal espessura,
      BigDecimal espessuraInformada) {
    List<ElementoVao> elementos = calculadoraElementosVao.calcular(parede, aberturas);
    BigDecimal areaElementosLocais =
        elementos.stream()
            .filter(elemento -> elemento.aplicavel() && elemento.cabeNaParede())
            .map(elemento -> elemento.comprimento().multiply(elemento.altura()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    EstimativaMaterial estimativa =
        calculadoraEstimativaAlvenaria.estimar(
            areaLiquida,
            areaElementosLocais,
            espessura,
            !aberturas.isEmpty(),
            material,
            espessuraInformada);
    return new Resultado(elementos, estimativa);
  }

  record Resultado(List<ElementoVao> elementos, EstimativaMaterial estimativa) {}
}
