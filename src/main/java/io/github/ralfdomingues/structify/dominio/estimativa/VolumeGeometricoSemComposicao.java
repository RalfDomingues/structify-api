package io.github.ralfdomingues.structify.dominio.estimativa;

import java.math.BigDecimal;

public record VolumeGeometricoSemComposicao(
    String elemento, BigDecimal volume, String memoriaCalculo) {}
