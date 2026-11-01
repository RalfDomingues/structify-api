package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import java.math.BigDecimal;
import java.util.List;

/** Calcula as grandezas geométricas líquidas da parede e das aberturas. */
final class CalculadorGeometriaParede {
  Resultado calcular(Parede parede, List<Abertura> aberturas) {
    BigDecimal areaBruta = parede.calcularArea();
    BigDecimal areaPortas = parede.calcularAreaPortas(aberturas);
    BigDecimal areaJanelas = parede.calcularAreaJanelas(aberturas);
    BigDecimal areaAberturas = parede.calcularAreaAberturas(aberturas);
    BigDecimal areaLiquida = parede.calcularAreaLiquida(aberturas);
    if (areaLiquida.compareTo(BigDecimal.ZERO) < 0)
      throw new AnaliseGeometricaInvalidaException(
          "A área total de aberturas não pode ser maior que a área da parede");
    return new Resultado(
        areaBruta,
        parede.calcularVolumeLiquido(aberturas),
        areaPortas,
        areaJanelas,
        areaAberturas,
        areaLiquida,
        "área total de aberturas = largura x altura x quantidade; área líquida = área bruta - área total de aberturas");
  }

  record Resultado(
      BigDecimal areaBruta,
      BigDecimal volume,
      BigDecimal areaPortas,
      BigDecimal areaJanelas,
      BigDecimal areaAberturas,
      BigDecimal areaLiquida,
      String memoriaCalculoAberturas) {}
}
