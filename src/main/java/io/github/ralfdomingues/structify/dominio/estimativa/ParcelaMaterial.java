package io.github.ralfdomingues.structify.dominio.estimativa;

import java.math.BigDecimal;

public record ParcelaMaterial(
    String origem,
    BigDecimal quantidade,
    String memoriaCalculo,
    String fonte,
    String politicaPerdas) {}
