package io.github.ralfdomingues.structify.dominio.regratecnica;

import java.math.BigDecimal;

record ReferenciaPesoAlvenaria(
    BigDecimal espessura, BigDecimal pesoPorArea, BigDecimal diferenca) {}
