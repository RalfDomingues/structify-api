package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;

/** Valida entradas geométricas, esforços e classes de concreto do perfil de flexão. */
final class ValidadorEntradaFlexaoConcreto {
  void validar(
      BigDecimal larguraM,
      BigDecimal alturaM,
      BigDecimal fckMPa,
      BigDecimal momentoPermanenteEstruturalKNm,
      BigDecimal momentoPermanenteOutrosKNm,
      BigDecimal momentoVariavelKNm) {
    if (larguraM == null
        || alturaM == null
        || fckMPa == null
        || larguraM.signum() <= 0
        || alturaM.signum() <= 0
        || fckMPa.signum() <= 0) {
      throw new IllegalArgumentException("Geometria e fck devem ser positivos");
    }
    for (BigDecimal momento :
        new BigDecimal[] {
          momentoPermanenteEstruturalKNm, momentoPermanenteOutrosKNm, momentoVariavelKNm
        }) {
      if (momento == null || momento.signum() < 0)
        throw new IllegalArgumentException("Momentos caracteristicos devem ser nao negativos");
    }
  }

  boolean fckAdmitido(BigDecimal fck) {
    return fck.stripTrailingZeros().scale() <= 0
        && fck.intValue() >= 20
        && fck.intValue() <= 50
        && fck.intValue() % 5 == 0;
  }
}
