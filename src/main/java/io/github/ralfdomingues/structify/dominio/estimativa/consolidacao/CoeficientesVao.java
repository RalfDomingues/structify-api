package io.github.ralfdomingues.structify.dominio.estimativa.consolidacao;

import java.math.BigDecimal;

record CoeficientesVao(String codigo, BigDecimal pecaPorMetro, BigDecimal argamassaPorMetro) {
  CoeficientesVao(String codigo, String peca, String argamassa) {
    this(codigo, new BigDecimal(peca), new BigDecimal(argamassa));
  }
}
