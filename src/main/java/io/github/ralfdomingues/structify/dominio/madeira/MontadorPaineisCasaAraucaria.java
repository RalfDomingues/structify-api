package io.github.ralfdomingues.structify.dominio.madeira;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.GeometriaMadeira;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Monta vedação e cargas distribuídas para cada painel da parede de madeira. */
final class MontadorPaineisCasaAraucaria {
  private final CalculadorPainelCasaAraucaria calculadorPainel =
      new CalculadorPainelCasaAraucaria();

  Resultado montar(
      Parede parede,
      List<Abertura> aberturas,
      List<BigDecimal> largurasPilares,
      List<BigDecimal> eixos) {
    List<ResultadoCasaAraucaria.Painel> paineis = new ArrayList<>();
    List<BigDecimal> pesos = new ArrayList<>();
    BigDecimal volumeVedacao = BigDecimal.ZERO;
    int quantidade = eixos.size() - 1;
    var vaos = GeometriaMadeira.posicionarAberturas(aberturas);
    for (int indice = 0; indice < quantidade; indice++) {
      BigDecimal inicio = eixos.get(indice);
      BigDecimal fim = eixos.get(indice + 1);
      var painel =
          calculadorPainel.calcular(
              parede,
              aberturas,
              largurasPilares.get(indice),
              largurasPilares.get(indice + 1),
              vaos,
              inicio,
              fim,
              indice,
              quantidade);
      paineis.add(painel.painel());
      pesos.add(painel.peso());
      volumeVedacao = volumeVedacao.add(painel.volume());
    }
    return new Resultado(List.copyOf(paineis), List.copyOf(pesos), volumeVedacao);
  }

  record Resultado(
      List<ResultadoCasaAraucaria.Painel> paineis,
      List<BigDecimal> pesos,
      BigDecimal volumeVedacao) {}
}
