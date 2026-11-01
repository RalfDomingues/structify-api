package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.PainelParede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import io.github.ralfdomingues.structify.dominio.viga.ResultadoViga;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Coordena o cálculo de vedação e viga de cada painel estrutural. */
final class MontadorPaineisEstruturais {
  private final CalculadorVedacaoPainelEstrutural calculadorVedacao =
      new CalculadorVedacaoPainelEstrutural();
  private final CalculadorVigaPainelEstrutural calculadorViga =
      new CalculadorVigaPainelEstrutural();

  List<PainelParede> montar(
      Parede parede,
      List<Abertura> aberturas,
      Material material,
      EntradaViga entradaViga,
      EntradaPilar entradaPilar,
      BigDecimal acaoLinearParede,
      List<BigDecimal> limites,
      int quantidadePaineis,
      boolean possuiEstruturaCompleta) {
    List<PainelParede> paineis = new ArrayList<>();
    for (int indice = 0; indice < quantidadePaineis; indice++) {
      BigDecimal inicio = limites.get(indice);
      BigDecimal fim = limites.get(indice + 1);
      var vedacao =
          calculadorVedacao.calcular(
              parede,
              aberturas,
              material,
              entradaPilar,
              acaoLinearParede,
              limites,
              indice,
              quantidadePaineis,
              possuiEstruturaCompleta);
      ResultadoViga viga =
          calculadorViga.calcular(
              entradaViga,
              acaoLinearParede,
              vedacao.cargaParedePainel(),
              inicio,
              fim,
              parede.comprimento());
      paineis.add(
          new PainelParede(
              indice + 1,
              inicio,
              fim,
              fim.subtract(inicio),
              viga,
              vedacao.resultadoMadeira(),
              vedacao.inicioVedacao(),
              vedacao.fimVedacao(),
              vedacao.fimVedacao().subtract(vedacao.inicioVedacao())));
    }
    return List.copyOf(paineis);
  }
}
