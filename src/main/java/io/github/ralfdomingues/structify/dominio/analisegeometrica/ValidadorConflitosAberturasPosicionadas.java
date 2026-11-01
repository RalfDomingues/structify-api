package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;
import java.util.List;

/** Verifica sobreposição e afastamento entre aberturas posicionadas. */
final class ValidadorConflitosAberturasPosicionadas {
  void validar(List<Abertura> posicionadas, boolean possuiElementosLocaisDeAlvenaria) {
    for (int indice = 0; indice < posicionadas.size(); indice++) {
      for (int outroIndice = indice + 1; outroIndice < posicionadas.size(); outroIndice++) {
        Abertura primeira = posicionadas.get(indice);
        Abertura segunda = posicionadas.get(outroIndice);
        BigDecimal afastamento =
            afastamentoAplicavel(primeira, possuiElementosLocaisDeAlvenaria)
                .max(afastamentoAplicavel(segunda, possuiElementosLocaisDeAlvenaria));
        if (naoRespeitamAfastamento(primeira, segunda, afastamento)) {
          throw new AnaliseGeometricaInvalidaException(
              afastamento.signum() == 0
                  ? "As zonas técnicas das aberturas não podem se sobrepor"
                  : "As aberturas posicionadas devem manter pelo menos 5 cm entre si");
        }
      }
    }
  }

  private BigDecimal afastamentoAplicavel(
      Abertura abertura, boolean possuiElementosLocaisDeAlvenaria) {
    return possuiElementosLocaisDeAlvenaria
            && abertura.largura().compareTo(new BigDecimal("1.50")) <= 0
        ? BigDecimal.ZERO
        : PoliticaPosicionamentoAberturas.AFASTAMENTO_OPERACIONAL;
  }

  private boolean naoRespeitamAfastamento(
      Abertura primeira, Abertura segunda, BigDecimal afastamento) {
    BigDecimal metade = afastamento.divide(BigDecimal.valueOf(2));
    return primeira
                .inicioHorizontal()
                .subtract(metade)
                .compareTo(segunda.fimHorizontal().add(metade))
            < 0
        && primeira
                .fimHorizontal()
                .add(metade)
                .compareTo(segunda.inicioHorizontal().subtract(metade))
            > 0
        && primeira.base().subtract(metade).compareTo(segunda.topo().add(metade)) < 0
        && primeira.topo().add(metade).compareTo(segunda.base().subtract(metade)) > 0;
  }
}
