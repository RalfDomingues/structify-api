package io.github.ralfdomingues.structify.dominio.madeira;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Compoe o trecho de Casa de Araucaria sem usar calculadoras de concreto. */
public final class AnaliseCasaAraucaria {
  private static final BigDecimal PESO_ESPECIFICO = new BigDecimal("5.3955");
  private static final BigDecimal LARGURA_VIGA = new BigDecimal("0.10");
  private static final BigDecimal ALTURA_VIGA = new BigDecimal("0.38");
  private static final BigDecimal INCREMENTO_LARGURA_FRECHAL = new BigDecimal("0.01");
  private static final BigDecimal LARGURA_INICIAL_ESTEIO = new BigDecimal("0.10");
  private static final BigDecimal LARGURA_MAXIMA_ESTEIO = new BigDecimal("0.30");
  private final DistribuidorPaineisCasaAraucaria distribuidorPaineis =
      new DistribuidorPaineisCasaAraucaria();
  private final ValidadorEntradaCasaAraucaria validadorEntrada =
      new ValidadorEntradaCasaAraucaria();
  private final CalculadorSolicitacoesCasaAraucaria calculadorSolicitacoes =
      new CalculadorSolicitacoesCasaAraucaria();
  private final CalculadoraPisoMadeira calculadoraPiso = new CalculadoraPisoMadeira();
  private final MontadorPaineisCasaAraucaria montadorPaineis = new MontadorPaineisCasaAraucaria();
  private final MontadorResultadoCasaAraucaria montadorResultado =
      new MontadorResultadoCasaAraucaria();

  public ResultadoCasaAraucaria calcular(
      Parede parede, List<Abertura> aberturas, BigDecimal larguraPilar) {
    return calcular(parede, aberturas, larguraPilar, true, null);
  }

  public ResultadoCasaAraucaria calcular(
      Parede parede, List<Abertura> aberturas, BigDecimal larguraPilar, EntradaPiso piso) {
    return calcular(parede, aberturas, larguraPilar, true, piso);
  }

  public ResultadoCasaAraucaria calcular(
      Parede parede,
      List<Abertura> aberturas,
      BigDecimal larguraPilar,
      boolean incluirEsteiosIntermediarios,
      EntradaPiso piso) {
    return calcular(
        parede, aberturas, larguraPilar, incluirEsteiosIntermediarios, piso, null, null);
  }

  public ResultadoCasaAraucaria calcular(
      Parede parede,
      List<Abertura> aberturas,
      BigDecimal larguraPilar,
      boolean incluirEsteiosIntermediarios,
      EntradaPiso piso,
      BigDecimal cargaPermanenteCompartilhada,
      BigDecimal cargaVariavelCompartilhada) {
    return calcular(
        parede,
        aberturas,
        larguraPilar,
        incluirEsteiosIntermediarios,
        piso,
        cargaPermanenteCompartilhada,
        cargaVariavelCompartilhada,
        List.of());
  }

  public ResultadoCasaAraucaria calcular(
      Parede parede,
      List<Abertura> aberturas,
      BigDecimal larguraPilar,
      boolean incluirEsteiosIntermediarios,
      EntradaPiso piso,
      BigDecimal cargaPermanenteCompartilhada,
      BigDecimal cargaVariavelCompartilhada,
      List<BigDecimal> apoiosIntermediarios) {
    boolean pisoCompartilhado =
        validadorEntrada.validar(
            piso != null, cargaPermanenteCompartilhada, cargaVariavelCompartilhada);
    List<BigDecimal> eixos =
        distribuidorPaineis.eixos(
            parede.comprimento(), incluirEsteiosIntermediarios, apoiosIntermediarios);
    var resultadoPiso =
        piso == null
            ? null
            : calculadoraPiso.calcular(
                parede.comprimento(),
                piso.profundidade(),
                piso.espessura(),
                piso.tipoUso(),
                piso.sobrecargaPersonalizada(),
                eixos,
                piso.apoiosIntermediarios());
    List<BigDecimal> largurasFrechais = new ArrayList<>(eixos.size() - 1);
    for (int indice = 1; indice < eixos.size(); indice++) largurasFrechais.add(LARGURA_VIGA);
    List<BigDecimal> alturasFrechais = new ArrayList<>(eixos.size() - 1);
    for (int indice = 1; indice < eixos.size(); indice++) alturasFrechais.add(ALTURA_VIGA);
    List<BigDecimal> largurasPilares = new ArrayList<>(eixos.size());
    for (int indice = 0; indice < eixos.size(); indice++)
      largurasPilares.add(LARGURA_INICIAL_ESTEIO);
    MontadorPaineisCasaAraucaria.Resultado montagemPaineis;
    InventarioEstruturaMadeira.Resultado inventario;
    CalculadoraEstruturaMadeira.Resultado solicitacoes;
    while (true) {
      montagemPaineis = montadorPaineis.montar(parede, aberturas, largurasPilares, eixos);
      var parametros =
          new InventarioEstruturaMadeira.Parametros(
              LARGURA_VIGA,
              ALTURA_VIGA,
              LARGURA_INICIAL_ESTEIO,
              LARGURA_INICIAL_ESTEIO,
              PESO_ESPECIFICO,
              largurasFrechais,
              largurasPilares,
              alturasFrechais);
      inventario = InventarioEstruturaMadeira.calcular(eixos, parede.altura(), parametros);
      solicitacoes =
          calculadorSolicitacoes.calcular(
              inventario,
              montagemPaineis.pesos(),
              distribuidorPaineis,
              eixos,
              parede.comprimento(),
              pisoCompartilhado,
              cargaPermanenteCompartilhada,
              cargaVariavelCompartilhada,
              resultadoPiso);
      boolean alterouSecao = false;
      for (int indice = 0; indice < largurasFrechais.size(); indice++) {
        var resistencia = solicitacoes.frechais().get(indice).resistenciaFlexao();
        BigDecimal larguraAtual = largurasFrechais.get(indice);
        BigDecimal alturaAtual = alturasFrechais.get(indice);
        if (resistencia != null
            && "CALCULADO_COMPARAVEL".equals(resistencia.estado())
            && !resistencia.secaoAtende()) {
          if (alturaAtual.compareTo(alturaMaximaFrechal(parede, aberturas, eixos, indice)) < 0) {
            BigDecimal larguraCandidata =
                larguraAtual.add(INCREMENTO_LARGURA_FRECHAL).setScale(2, RoundingMode.CEILING);
            BigDecimal alturaCandidata = alturaAtual.add(INCREMENTO_LARGURA_FRECHAL);
            if (resistencia.secaoAtende() || larguraAtual.compareTo(new BigDecimal("0.30")) >= 0) {
              largurasFrechais.set(indice, larguraAtual);
              alturasFrechais.set(indice, alturaCandidata);
            } else {
              largurasFrechais.set(indice, larguraCandidata);
            }
            alterouSecao = true;
          } else {
            BigDecimal larguraCandidata =
                larguraAtual.add(INCREMENTO_LARGURA_FRECHAL).setScale(2, RoundingMode.CEILING);
            largurasFrechais.set(indice, larguraCandidata);
            alterouSecao = true;
          }
        }
      }
      for (int indice = 0; indice < largurasPilares.size(); indice++) {
        var limite = solicitacoes.limitesCargaPilares().get(indice);
        BigDecimal larguraAtual = largurasPilares.get(indice);
        BigDecimal larguraMaxima = larguraMaximaPilar(indice, eixos);
        if ("CALCULADO_COMPARAVEL".equals(limite.estado())
            && !limite.capacidadeSuficiente()
            && larguraAtual.compareTo(LARGURA_MAXIMA_ESTEIO) < 0
            && larguraAtual.compareTo(larguraMaxima) < 0) {
          BigDecimal candidata =
              larguraAtual.add(INCREMENTO_LARGURA_FRECHAL).setScale(2, RoundingMode.CEILING);
          if (candidata.compareTo(LARGURA_MAXIMA_ESTEIO) <= 0
              && candidata.compareTo(larguraMaxima) <= 0
              && geometriaPaineisValida(
                  parede, aberturas, largurasPilares, indice, candidata, eixos)) {
            largurasPilares.set(indice, candidata);
            alterouSecao = true;
          }
        }
      }
      if (!alterouSecao) break;
    }
    List<ResultadoCasaAraucaria.Painel> paineis = montagemPaineis.paineis();
    BigDecimal volumeVedacao = montagemPaineis.volumeVedacao();
    return montadorResultado.montar(
        paineis,
        inventario,
        solicitacoes,
        resultadoPiso,
        volumeVedacao,
        incluirEsteiosIntermediarios,
        pisoCompartilhado);
  }

  private BigDecimal alturaMaximaFrechal(
      Parede parede, List<Abertura> aberturas, List<BigDecimal> eixos, int indice) {
    BigDecimal maxima = parede.altura();
    for (Abertura abertura : aberturas) {
      if (abertura.possuiPosicaoInformada()
          && abertura.inicioHorizontal().compareTo(eixos.get(indice + 1)) < 0
          && abertura.fimHorizontal().compareTo(eixos.get(indice)) > 0) {
        maxima = maxima.min(parede.altura().subtract(abertura.topo()));
      }
    }
    return maxima;
  }

  private BigDecimal larguraMaximaPilar(int indice, List<BigDecimal> eixos) {
    BigDecimal distancia = null;
    if (indice > 0) distancia = eixos.get(indice).subtract(eixos.get(indice - 1));
    if (indice < eixos.size() - 1) {
      BigDecimal proxima = eixos.get(indice + 1).subtract(eixos.get(indice));
      distancia = distancia == null ? proxima : distancia.min(proxima);
    }
    return distancia.multiply(new BigDecimal("0.45"));
  }

  private boolean geometriaPaineisValida(
      Parede parede,
      List<Abertura> aberturas,
      List<BigDecimal> largurasAtuais,
      int indice,
      BigDecimal candidata,
      List<BigDecimal> eixos) {
    List<BigDecimal> tentativa = new ArrayList<>(largurasAtuais);
    tentativa.set(indice, candidata);
    try {
      montadorPaineis.montar(parede, aberturas, tentativa, eixos);
      return true;
    } catch (AnaliseGeometricaInvalidaException geometriaInvalida) {
      return false;
    }
  }

  public record EntradaPiso(
      BigDecimal profundidade,
      BigDecimal espessura,
      String tipoUso,
      BigDecimal sobrecargaPersonalizada,
      List<BigDecimal> apoiosIntermediarios) {
    public EntradaPiso {
      apoiosIntermediarios =
          apoiosIntermediarios == null ? List.of() : List.copyOf(apoiosIntermediarios);
    }

    public EntradaPiso(
        BigDecimal profundidade,
        BigDecimal espessura,
        String tipoUso,
        BigDecimal sobrecargaPersonalizada) {
      this(profundidade, espessura, tipoUso, sobrecargaPersonalizada, List.of());
    }
  }
}
