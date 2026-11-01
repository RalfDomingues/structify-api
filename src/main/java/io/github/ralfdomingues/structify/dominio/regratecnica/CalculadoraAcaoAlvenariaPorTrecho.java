package io.github.ralfdomingues.structify.dominio.regratecnica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Peso da alvenaria remanescente, convertido em ação uniforme equivalente no trecho. */
public final class CalculadoraAcaoAlvenariaPorTrecho {
  private static final BigDecimal ZERO = BigDecimal.ZERO;

  public BigDecimal areaLiquida(
      Parede parede, List<Abertura> aberturas, BigDecimal inicio, BigDecimal fim) {
    BigDecimal comprimento = fim.subtract(inicio);
    BigDecimal area = comprimento.multiply(parede.altura());
    for (Abertura abertura : aberturas) {
      BigDecimal areaDescontada =
          abertura.possuiPosicaoInformada()
              ? intersecao(inicio, fim, abertura.inicioHorizontal(), abertura.fimHorizontal())
                  .multiply(abertura.altura())
              : abertura
                  .calcularAreaTotal()
                  .multiply(comprimento)
                  .divide(parede.comprimento(), 12, RoundingMode.HALF_UP);
      area = area.subtract(areaDescontada);
    }
    return area.max(ZERO);
  }

  public BigDecimal acaoMedia(
      Parede parede,
      List<Abertura> aberturas,
      BigDecimal pesoPorArea,
      BigDecimal inicio,
      BigDecimal fim) {
    return areaLiquida(parede, aberturas, inicio, fim)
        .multiply(pesoPorArea)
        .divide(fim.subtract(inicio), 8, RoundingMode.HALF_UP);
  }

  private BigDecimal intersecao(
      BigDecimal inicioA, BigDecimal fimA, BigDecimal inicioB, BigDecimal fimB) {
    return fimA.min(fimB).subtract(inicioA.max(inicioB)).max(ZERO);
  }
}
