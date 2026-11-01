package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.regratecnica.CalculadoraAcaoAlvenariaPorTrecho;
import io.github.ralfdomingues.structify.dominio.regratecnica.RegraCargaLinearAlvenaria;
import java.math.BigDecimal;
import java.util.List;

/** Calcula a ação média de alvenaria atribuída a um painel estrutural. */
final class CalculadorVedacaoAlvenariaPainel {
  private final CalculadoraAcaoAlvenariaPorTrecho calculadoraAcao =
      new CalculadoraAcaoAlvenariaPorTrecho();
  private final RegraCargaLinearAlvenaria regraCarga = new RegraCargaLinearAlvenaria();

  BigDecimal calcular(
      Parede parede,
      List<Abertura> aberturas,
      Material material,
      BigDecimal inicio,
      BigDecimal fim) {
    BigDecimal pesoPorArea = regraCarga.pesoPorAreaNominal(parede, material);
    return calculadoraAcao.acaoMedia(parede, aberturas, pesoPorArea, inicio, fim);
  }
}
