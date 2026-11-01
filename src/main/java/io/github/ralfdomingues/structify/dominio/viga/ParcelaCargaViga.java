package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;

public record ParcelaCargaViga(
    String codigo,
    String descricao,
    BigDecimal valor,
    String unidade,
    String natureza,
    String memoriaCalculo) {}
