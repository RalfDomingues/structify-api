package io.github.ralfdomingues.structify.dominio.estimativa;

import java.math.BigDecimal;
import java.util.List;

public record TotalMaterial(
    String material, String unidade, BigDecimal quantidade, List<ParcelaMaterial> parcelas) {}
