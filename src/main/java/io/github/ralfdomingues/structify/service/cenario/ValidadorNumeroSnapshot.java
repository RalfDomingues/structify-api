package io.github.ralfdomingues.structify.service.cenario;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;

/** Aplica o limite comum aos valores numéricos serializados nos snapshots. */
final class ValidadorNumeroSnapshot {
  private static final BigDecimal LIMITE = new BigDecimal("1000000000");

  private ValidadorNumeroSnapshot() {}

  static boolean dentroDoLimite(JsonNode valor) {
    if (!valor.isNumber()) return false;
    BigDecimal numero = valor.decimalValue();
    // Escala limitada evita que números minúsculos com expoentes extremos
    // disparen trabajo y asignaciones enormes en operaciones posteriores.
    return numero.scale() >= -100 && numero.scale() <= 100 && numero.abs().compareTo(LIMITE) <= 0;
  }
}
