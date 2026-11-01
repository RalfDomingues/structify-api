package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;

/**
 * Folga operacional do editor, adotada para evitar contatos geometricamente ambiguos. Nao
 * representa afastamento construtivo ou exigencia normativa.
 */
public final class PoliticaPosicionamentoAberturas {

  public static final BigDecimal AFASTAMENTO_OPERACIONAL = new BigDecimal("0.05");

  private PoliticaPosicionamentoAberturas() {}
}
