package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;
import java.util.List;

public class ValidadorReservaVerticalLaje {
  private static final BigDecimal LARGURA_MAXIMA_VERGA_PADRAO = new BigDecimal("1.50");
  private static final BigDecimal ALTURA_VERGA_PADRAO = new BigDecimal("0.10");

  public void validar(
      BigDecimal alturaParede,
      BigDecimal espessuraLaje,
      List<Abertura> aberturas,
      boolean alvenaria) {
    if (espessuraLaje == null) return;
    if (espessuraLaje.compareTo(alturaParede) > 0) {
      throw new AnaliseGeometricaInvalidaException(
          "A espessura da laje deve caber dentro da altura total da parede");
    }
    BigDecimal inicioLaje = alturaParede.subtract(espessuraLaje);
    for (Abertura abertura : aberturas) {
      if (!abertura.possuiPosicaoInformada()) continue;
      BigDecimal alturaVerga =
          alvenaria && abertura.largura().compareTo(LARGURA_MAXIMA_VERGA_PADRAO) <= 0
              ? ALTURA_VERGA_PADRAO
              : BigDecimal.ZERO;
      if (abertura.topo().add(alturaVerga).compareTo(inicioLaje) > 0) {
        throw new AnaliseGeometricaInvalidaException(
            "A abertura e sua zona técnica não podem atravessar a faixa ocupada pela laje");
      }
    }
  }
}
