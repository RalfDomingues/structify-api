package io.github.ralfdomingues.structify.api.analisegeometrica;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;

public record PisoMadeiraRequest(
    @NotNull @Positive BigDecimal profundidade,
    @NotNull @Positive BigDecimal espessura,
    String tipoUso,
    @DecimalMin("0.0") BigDecimal sobrecargaPersonalizada,
    /** Apoios interiores medidos desde a extremidade apoiada na parede analisada. */
    List<@NotNull @Positive BigDecimal> apoiosIntermediarios) {
  public PisoMadeiraRequest(
      BigDecimal profundidade,
      BigDecimal espessura,
      String tipoUso,
      BigDecimal sobrecargaPersonalizada) {
    this(profundidade, espessura, tipoUso, sobrecargaPersonalizada, List.of());
  }
}
