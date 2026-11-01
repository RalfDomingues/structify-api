package io.github.ralfdomingues.structify.dominio.estimativa.madeira;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import java.math.BigDecimal;

/** Centraliza as bitolas didáticas escaladas a partir da seção de referência da vedação. */
final class PerfilVedacaoMadeira {
  private static final BigDecimal MODULO_TABUA = new BigDecimal("0.30");
  private static final BigDecimal ESPESSURA_REFERENCIA_PAREDE = new BigDecimal("0.10");
  private static final BigDecimal ESPESSURA_REFERENCIA_TABUA = new BigDecimal("0.025");
  private static final BigDecimal ESPESSURA_REFERENCIA_MATA_JUNTA = new BigDecimal("0.012");
  private static final BigDecimal LARGURA_MATA_JUNTA = new BigDecimal("0.06");

  private PerfilVedacaoMadeira() {}

  static BigDecimal moduloTabua() {
    return MODULO_TABUA;
  }

  static InventarioVedacaoMadeira.Parametros parametros(Parede parede) {
    // Família geométrica didática: 10 cm de parede correspondem à tábua de 2,5 cm documentada.
    BigDecimal escala = parede.espessura().divide(ESPESSURA_REFERENCIA_PAREDE);
    return new InventarioVedacaoMadeira.Parametros(
        MODULO_TABUA,
        ESPESSURA_REFERENCIA_TABUA.multiply(escala),
        LARGURA_MATA_JUNTA,
        ESPESSURA_REFERENCIA_MATA_JUNTA.multiply(escala));
  }
}
