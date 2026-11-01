package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import java.math.BigDecimal;
import java.util.List;

/** Verifica posição e afastamento dos apoios intermediários em relação à parede e aos vãos. */
final class ValidadorApoiosIntermediarios {
  void validar(
      List<BigDecimal> apoios,
      BigDecimal comprimento,
      BigDecimal dimensaoPilar,
      List<Abertura> aberturas) {
    BigDecimal anterior = BigDecimal.ZERO;
    BigDecimal limiteExtremo = dimensaoPilar.multiply(new BigDecimal("1.5"));
    for (BigDecimal apoio : apoios) {
      if (apoio == null
          || apoio.subtract(anterior).compareTo(dimensaoPilar) <= 0
          || apoio.compareTo(limiteExtremo) <= 0
          || comprimento.subtract(apoio).compareTo(limiteExtremo) <= 0) {
        throw new AnaliseGeometricaInvalidaException(
            "Apoios intermediários devem estar ordenados, dentro da parede e sem sobreposição");
      }
      BigDecimal metade = dimensaoPilar.divide(BigDecimal.valueOf(2));
      for (Abertura abertura : aberturas) {
        if (abertura.possuiPosicaoInformada()
            && apoio.subtract(metade).compareTo(abertura.fimHorizontal()) < 0
            && apoio.add(metade).compareTo(abertura.inicioHorizontal()) > 0) {
          throw new AnaliseGeometricaInvalidaException(
              "Um apoio intermediário coincide com uma abertura");
        }
      }
      anterior = apoio;
    }
  }
}
