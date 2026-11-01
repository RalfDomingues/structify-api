package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.dominio.avaliacao.AvaliadorConfiguracao;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.PainelParede;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.consolidacao.ConsolidadorMateriais;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** Executa o fluxo completo de análise da parede a partir dos componentes de domínio. */
final class ExecutadorAnaliseGeometricaParede {
  private final CalculadorEstimativaParede calculadorEstimativa = new CalculadorEstimativaParede();
  private final CalculadorGeometriaParede calculadorGeometria = new CalculadorGeometriaParede();
  private final AvaliadorRegrasParede avaliadorRegras = new AvaliadorRegrasParede();
  private final ValidadorEntradaAnaliseGeometrica validadorEntrada =
      new ValidadorEntradaAnaliseGeometrica();
  private final MontadorDistribuicaoEstrutural montadorDistribuicao =
      new MontadorDistribuicaoEstrutural();
  private final ConsolidadorMateriais consolidadorMateriais = new ConsolidadorMateriais();
  private final AvaliadorConfiguracao avaliadorConfiguracao = new AvaliadorConfiguracao();
  private final MontadorResultadoAnaliseGeometrica montadorResultado =
      new MontadorResultadoAnaliseGeometrica();

  ResultadoAnaliseGeometrica analisar(
      BigDecimal comprimento,
      BigDecimal altura,
      BigDecimal espessura,
      String codigoMaterial,
      List<Abertura> aberturas,
      EntradaViga entradaViga,
      EntradaPilar entradaPilar,
      List<BigDecimal> posicoesApoiosIntermediarios) {
    Parede paredeInformada = new Parede(comprimento, altura, espessura);
    Material material =
        validadorEntrada.validar(
            paredeInformada, altura, codigoMaterial, aberturas, entradaViga, entradaPilar);
    var geometriaInformada = calculadorGeometria.calcular(paredeInformada, aberturas);
    var estimativaInicial =
        calculadorEstimativa.calcular(
            paredeInformada,
            aberturas,
            material,
            geometriaInformada.areaLiquida(),
            espessura,
            espessura);
    BigDecimal espessuraAdotada =
        estimativaInicial.estimativa().espessuraReferenciaMetros() == null
            ? espessura
            : estimativaInicial.estimativa().espessuraReferenciaMetros();
    Parede parede = new Parede(comprimento, altura, espessuraAdotada);
    validadorEntrada.validar(parede, altura, codigoMaterial, aberturas, entradaViga, entradaPilar);
    var geometria = calculadorGeometria.calcular(parede, aberturas);
    var resultadoEstimativa =
        espessuraAdotada.compareTo(espessura) == 0
            ? estimativaInicial
            : calculadorEstimativa.calcular(
                parede, aberturas, material, geometria.areaLiquida(), espessuraAdotada, espessura);
    EstimativaMaterial estimativaMaterial = resultadoEstimativa.estimativa();
    var resultadoRegras =
        avaliadorRegras.avaliar(
            parede, material, aberturas, resultadoEstimativa.elementos(), entradaViga);
    var resultadosRegras = resultadoRegras.regras();
    var elementosVao = resultadoRegras.elementosVao();
    ResultadoDistribuicaoEstrutural distribuicao =
        montadorDistribuicao.montar(
            parede,
            aberturas,
            material,
            entradaViga,
            entradaPilar,
            resultadosRegras.getFirst().valor(),
            posicoesApoiosIntermediarios);
    boolean possuiVigaCalculada =
        distribuicao.paineis().stream().map(PainelParede::resultadoViga).anyMatch(Objects::nonNull);
    if (entradaPilar != null && !possuiVigaCalculada) {
      throw new AnaliseGeometricaInvalidaException(
          "O pilar exige uma viga calculada para fornecer sua reação de apoio");
    }
    var consolidacao =
        consolidadorMateriais.consolidar(
            estimativaMaterial, elementosVao, distribuicao, entradaViga);
    var avaliacao =
        avaliadorConfiguracao.avaliar(
            estimativaMaterial,
            resultadosRegras,
            distribuicao,
            aberturas,
            elementosVao,
            entradaViga != null,
            entradaPilar != null);
    return montadorResultado.montar(
        geometria,
        estimativaMaterial,
        resultadosRegras,
        distribuicao,
        avaliacao,
        elementosVao,
        consolidacao);
  }
}
