package io.github.ralfdomingues.structify.dominio.regratecnica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.ComposicaoMadeiraTradicional;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.InventarioVedacaoMadeira;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Peso da vedacao apenas; vigas, pilares e piso superior sao parcelas independentes. */
public class CalculadoraAcaoLinearMadeira {
  // IPT, ficha pinho-do-parana: densidade aparente 550 kg/m3 a 15% de umidade.
  private static final BigDecimal PESO_ESPECIFICO_ARAUCARIA = new BigDecimal("5.3955");

  public ResultadoAcaoLinearMadeira calcular(Parede parede, List<Abertura> aberturas) {
    var inventario =
        InventarioVedacaoMadeira.calcular(
            parede, aberturas, ComposicaoMadeiraTradicional.parametros(parede));
    return resultado(inventario, parede.comprimento());
  }

  public ResultadoAcaoLinearMadeira calcularTrecho(
      Parede parede, List<Abertura> aberturas, BigDecimal inicio, BigDecimal fim) {
    var inventario =
        InventarioVedacaoMadeira.calcularTrecho(
            parede, aberturas, ComposicaoMadeiraTradicional.parametros(parede), inicio, fim);
    return resultado(inventario, fim.subtract(inicio));
  }

  private ResultadoAcaoLinearMadeira resultado(
      InventarioVedacaoMadeira.Resultado inventario, BigDecimal comprimento) {
    BigDecimal pesoTotal = inventario.volumeTotal().multiply(PESO_ESPECIFICO_ARAUCARIA);
    BigDecimal acaoLinear = pesoTotal.divide(comprimento, 8, RoundingMode.HALF_UP);
    return new ResultadoAcaoLinearMadeira(
        acaoLinear,
        inventario.volumeTotal(),
        pesoTotal,
        inventario.volumeTabuas(),
        inventario.volumeMataJuntas());
  }

  public record ResultadoAcaoLinearMadeira(
      BigDecimal acaoLinear,
      BigDecimal volumeTotal,
      BigDecimal pesoTotal,
      BigDecimal volumeTabuas,
      BigDecimal volumeMataJuntas) {}
}
