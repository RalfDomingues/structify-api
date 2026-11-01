package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.util.List;

/** Confere se cada abertura cabe nas dimensões gerais da parede. */
final class ValidadorDimensoesAberturas {
  void validar(Parede parede, List<Abertura> aberturas) {
    for (Abertura abertura : aberturas) {
      if (abertura.largura().compareTo(parede.comprimento()) > 0) {
        throw new AnaliseGeometricaInvalidaException(
            "A largura de uma abertura não pode ser maior que o comprimento da parede");
      }
      if (abertura.altura().compareTo(parede.altura()) > 0) {
        throw new AnaliseGeometricaInvalidaException(
            "A altura de uma abertura não pode ser maior que a altura da parede");
      }
    }
  }
}
