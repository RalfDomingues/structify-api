package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.viga.CalculadoraVigaBiapoiada;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import io.github.ralfdomingues.structify.dominio.viga.ResultadoViga;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Ajusta a área tributária e calcula a viga correspondente a um painel. */
final class CalculadorVigaPainelEstrutural {
  private final CalculadoraVigaBiapoiada calculadoraViga = new CalculadoraVigaBiapoiada();

  ResultadoViga calcular(
      EntradaViga entradaViga,
      BigDecimal acaoLinearParede,
      BigDecimal cargaParedePainel,
      BigDecimal inicio,
      BigDecimal fim,
      BigDecimal comprimentoParede) {
    if (entradaViga == null || acaoLinearParede == null) return null;
    BigDecimal areaInfluencia =
        entradaViga.areaInfluenciaLaje() == null
            ? null
            : entradaViga
                .areaInfluenciaLaje()
                .multiply(fim.subtract(inicio))
                .divide(comprimentoParede, 8, RoundingMode.HALF_UP);
    EntradaViga entradaPainel =
        new EntradaViga(
            entradaViga.largura(),
            entradaViga.fck(),
            entradaViga.cargaLajePorArea(),
            areaInfluencia,
            entradaViga.vaoLaje(),
            entradaViga.espessuraLaje(),
            entradaViga.tipoUsoLaje(),
            entradaViga.sobrecargaPersonalizadaLaje(),
            entradaViga.cargaAdicionalLinear(),
            entradaViga.naturezaCargaAdicional());
    return calculadoraViga.calcular(entradaPainel, cargaParedePainel, fim.subtract(inicio));
  }
}
