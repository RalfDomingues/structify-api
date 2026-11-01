package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;
import java.util.List;

/** Confere o espaço total ocupado pelas aberturas ainda sem posição explícita. */
final class ValidadorLarguraAberturasNaoPosicionadas {
  void validar(Parede parede, List<Abertura> aberturas) {
    BigDecimal larguraTotal =
        aberturas.stream()
            .filter(abertura -> !abertura.possuiPosicaoInformada())
            .map(abertura -> abertura.largura().multiply(BigDecimal.valueOf(abertura.quantidade())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    if (larguraTotal.compareTo(parede.comprimento()) > 0) {
      throw new AnaliseGeometricaInvalidaException(
          "As aberturas entram em conflito: a soma das larguras não pode ser maior que o comprimento da parede");
    }
  }
}
