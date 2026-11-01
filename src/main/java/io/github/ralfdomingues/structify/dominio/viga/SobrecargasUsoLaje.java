package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;
import java.util.Map;

/** Tabela de sobrecargas por tipo de uso aceita pelo modelo simplificado de lajes. */
final class SobrecargasUsoLaje {
  private static final Map<String, BigDecimal> VALORES =
      Map.of(
          "RESIDENCIAL_GERAL",
          new BigDecimal("1.5"),
          "SERVICO_LAVANDERIA",
          new BigDecimal("2.0"),
          "VARANDA",
          new BigDecimal("2.5"),
          "COBERTURA_MANUTENCAO",
          new BigDecimal("1.0"));

  private SobrecargasUsoLaje() {}

  static boolean reconhecida(String tipoUso) {
    return VALORES.containsKey(tipoUso);
  }

  static BigDecimal obter(String tipoUso) {
    return VALORES.get(tipoUso);
  }
}
