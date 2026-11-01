package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.util.List;

/** Combina o peso da vedação com as reações individuais ou compartilhadas do piso. */
final class CalculadorSolicitacoesCasaAraucaria {
  private final CalculadoraEstruturaMadeira calculadora = new CalculadoraEstruturaMadeira();

  CalculadoraEstruturaMadeira.Resultado calcular(
      InventarioEstruturaMadeira.Resultado inventario,
      List<BigDecimal> pesos,
      DistribuidorPaineisCasaAraucaria distribuidor,
      List<BigDecimal> eixos,
      BigDecimal comprimento,
      boolean pisoCompartilhado,
      BigDecimal cargaPermanente,
      BigDecimal cargaVariavel,
      CalculadoraPisoMadeira.Resultado piso) {
    if (pisoCompartilhado) {
      return calculadora.calcular(
          inventario,
          pesos,
          distribuidor.cargasPorPainel(eixos, comprimento, cargaPermanente),
          distribuidor.cargasPorPainel(eixos, comprimento, cargaVariavel));
    }
    if (piso == null) return calculadora.calcular(inventario, pesos);
    return calculadora.calcular(
        inventario,
        pesos,
        piso.reacoesPermanentesNoFrechalPorPainel(),
        piso.reacoesVariaveisNoFrechalPorPainel());
  }
}
