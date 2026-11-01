package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.PainelParede;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.PilarDistribuido;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.RegraDistribuicaoPaineis;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import java.math.BigDecimal;
import java.util.List;

public class MontadorDistribuicaoEstrutural {
  private final CalculadorLimitesPaineisEstruturais calculadorLimites =
      new CalculadorLimitesPaineisEstruturais();
  private final MontadorMemoriaDistribuicaoEstrutural montadorMemoria =
      new MontadorMemoriaDistribuicaoEstrutural();
  private final MontadorPaineisEstruturais montadorPaineis = new MontadorPaineisEstruturais();
  private final MontadorPilaresDistribuidos montadorPilares = new MontadorPilaresDistribuidos();

  public ResultadoDistribuicaoEstrutural montar(
      Parede parede,
      List<Abertura> aberturas,
      Material material,
      EntradaViga entradaViga,
      EntradaPilar entradaPilar,
      BigDecimal acaoLinearParede) {
    return montar(
        parede, aberturas, material, entradaViga, entradaPilar, acaoLinearParede, List.of());
  }

  public ResultadoDistribuicaoEstrutural montar(
      Parede parede,
      List<Abertura> aberturas,
      Material material,
      EntradaViga entradaViga,
      EntradaPilar entradaPilar,
      BigDecimal acaoLinearParede,
      List<BigDecimal> apoiosIntermediarios) {
    BigDecimal comprimentoParede = parede.comprimento();
    boolean possuiEstruturaCompleta = entradaViga != null && entradaPilar != null;
    var resultadoLimites =
        calculadorLimites.calcular(
            comprimentoParede,
            aberturas,
            entradaPilar,
            possuiEstruturaCompleta,
            apoiosIntermediarios);
    List<BigDecimal> apoios = resultadoLimites.apoios();
    int quantidadePaineis = resultadoLimites.quantidadePaineis();
    List<BigDecimal> limites = resultadoLimites.limites();
    List<PainelParede> paineis =
        montadorPaineis.montar(
            parede,
            aberturas,
            material,
            entradaViga,
            entradaPilar,
            acaoLinearParede,
            limites,
            quantidadePaineis,
            possuiEstruturaCompleta);
    List<PilarDistribuido> pilares =
        montadorPilares.montar(
            paineis, limites, quantidadePaineis, comprimentoParede, entradaPilar);

    String memoriaDistribuicao =
        montadorMemoria.montar(apoios, possuiEstruturaCompleta, entradaViga != null);
    return new ResultadoDistribuicaoEstrutural(
        "PAINEL-GEO-001",
        quantidadePaineis,
        pilares.size(),
        RegraDistribuicaoPaineis.COMPRIMENTO_ALVO,
        RegraDistribuicaoPaineis.COMPRIMENTO_MINIMO_REFERENCIA,
        RegraDistribuicaoPaineis.COMPRIMENTO_MAXIMO_REFERENCIA,
        List.copyOf(paineis),
        List.copyOf(pilares),
        "NAO_VERIFICADO",
        memoriaDistribuicao,
        "Melo (2013), diretrizes de concepção estrutural; Pinheiro, Muzardo e Santos, seção 4.4.",
        "Distribuição geométrica preliminar. Não verifica resistência, estabilidade, vento, ligações, juntas ou fundações.");
  }
}
