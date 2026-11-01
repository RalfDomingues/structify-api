package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Valida dimensões, uso e apoios informados para o cálculo do piso de madeira. */
final class ValidadorEntradaPisoMadeira {
  private static final Map<String, BigDecimal> SOBRECARGAS =
      Map.of(
          "RESIDENCIAL_GERAL", new BigDecimal("1.5"),
          "SERVICO_LAVANDERIA", new BigDecimal("2.0"),
          "VARANDA", new BigDecimal("2.5"));

  BigDecimal validar(
      BigDecimal comprimento,
      BigDecimal profundidade,
      BigDecimal espessura,
      String tipoUso,
      BigDecimal sobrecargaPersonalizada,
      List<BigDecimal> apoiosIntermediarios) {
    if (comprimento == null
        || comprimento.signum() <= 0
        || profundidade == null
        || profundidade.signum() <= 0
        || espessura == null
        || espessura.signum() <= 0) {
      throw new IllegalArgumentException(
          "Comprimento, profundidade e espessura do piso devem ser positivos");
    }
    BigDecimal sobrecarga =
        tipoUso == null
            ? BigDecimal.ZERO
            : "PERSONALIZADO".equals(tipoUso) ? sobrecargaPersonalizada : SOBRECARGAS.get(tipoUso);
    if (sobrecarga == null || sobrecarga.signum() < 0) {
      throw new IllegalArgumentException(
          "Informe um tipo de uso válido e sua sobrecarga não negativa");
    }
    BigDecimal anterior = BigDecimal.ZERO;
    for (BigDecimal apoio :
        apoiosIntermediarios == null ? List.<BigDecimal>of() : apoiosIntermediarios) {
      if (apoio == null || apoio.compareTo(anterior) <= 0 || apoio.compareTo(profundidade) >= 0) {
        throw new IllegalArgumentException(
            "Apoios intermediários do piso devem ser crescentes e internos ao vão");
      }
      anterior = apoio;
    }
    return sobrecarga;
  }
}
