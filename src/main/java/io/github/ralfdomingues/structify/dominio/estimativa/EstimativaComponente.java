package io.github.ralfdomingues.structify.dominio.estimativa;

import java.math.BigDecimal;

public record EstimativaComponente(
    String componente,
    BigDecimal quantidade,
    String unidade,
    String memoriaCalculo,
    String metodoPerda,
    BigDecimal percentualPerda,
    String fontePerda,
    String incidenciaPerda) {}
