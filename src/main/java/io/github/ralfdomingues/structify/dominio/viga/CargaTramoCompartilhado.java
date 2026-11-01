package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;

record CargaTramoCompartilhado(
    BigDecimal inicio, BigDecimal fim, BigDecimal qInicio, BigDecimal qFim) {}
