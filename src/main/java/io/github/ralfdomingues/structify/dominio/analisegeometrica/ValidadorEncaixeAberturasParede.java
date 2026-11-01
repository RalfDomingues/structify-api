package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.util.List;

/** Valida limites, afastamentos e conflitos entre aberturas em uma parede. */
final class ValidadorEncaixeAberturasParede {
  private final ValidadorDimensoesAberturas validadorDimensoes = new ValidadorDimensoesAberturas();
  private final ValidadorPosicoesAberturas validadorPosicoes = new ValidadorPosicoesAberturas();
  private final ValidadorConflitosAberturasPosicionadas validadorConflitos =
      new ValidadorConflitosAberturasPosicionadas();
  private final ValidadorLarguraAberturasNaoPosicionadas validadorLarguraTotal =
      new ValidadorLarguraAberturasNaoPosicionadas();

  void validar(Parede parede, List<Abertura> aberturas, boolean possuiElementosLocaisDeAlvenaria) {
    validadorDimensoes.validar(parede, aberturas);
    List<Abertura> posicionadas =
        aberturas.stream().filter(Abertura::possuiPosicaoInformada).toList();
    validadorPosicoes.validar(parede, posicionadas, possuiElementosLocaisDeAlvenaria);
    validadorConflitos.validar(posicionadas, possuiElementosLocaisDeAlvenaria);
    validadorLarguraTotal.validar(parede, aberturas);
  }
}
