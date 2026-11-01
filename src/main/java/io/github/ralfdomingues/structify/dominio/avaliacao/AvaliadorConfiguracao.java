package io.github.ralfdomingues.structify.dominio.avaliacao;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import java.util.ArrayList;
import java.util.List;

public class AvaliadorConfiguracao {
  private final VerificadorConflitosGeometricos verificadorConflitosGeometricos =
      new VerificadorConflitosGeometricos();
  private final VerificadorLimitesResistentes verificadorLimitesResistentes =
      new VerificadorLimitesResistentes();
  private final VerificadorRegrasTecnicas verificadorRegrasTecnicas =
      new VerificadorRegrasTecnicas();
  private final VerificadorCompletudeEstrutural verificadorCompletude =
      new VerificadorCompletudeEstrutural();
  private final VerificadorAplicabilidadeMateriais verificadorMateriais =
      new VerificadorAplicabilidadeMateriais();
  private final MontadorResultadoAvaliacao montadorResultado = new MontadorResultadoAvaliacao();

  public AvaliacaoConfiguracao avaliar(
      EstimativaMaterial estimativa,
      List<ResultadoRegraTecnica> regras,
      ResultadoDistribuicaoEstrutural distribuicao,
      boolean vigaSolicitada,
      boolean pilarSolicitado) {
    return avaliar(estimativa, regras, distribuicao, List.of(), vigaSolicitada, pilarSolicitado);
  }

  public AvaliacaoConfiguracao avaliar(
      EstimativaMaterial estimativa,
      List<ResultadoRegraTecnica> regras,
      ResultadoDistribuicaoEstrutural distribuicao,
      List<Abertura> aberturas,
      boolean vigaSolicitada,
      boolean pilarSolicitado) {
    return avaliar(
        estimativa, regras, distribuicao, aberturas, List.of(), vigaSolicitada, pilarSolicitado);
  }

  public AvaliacaoConfiguracao avaliar(
      EstimativaMaterial estimativa,
      List<ResultadoRegraTecnica> regras,
      ResultadoDistribuicaoEstrutural distribuicao,
      List<Abertura> aberturas,
      List<ElementoVao> elementosVao,
      boolean vigaSolicitada,
      boolean pilarSolicitado) {
    List<String> impedimentos = new ArrayList<>();
    List<String> ressalvas = new ArrayList<>();
    List<String> atendidos = new ArrayList<>();
    boolean vedacaoMadeira =
        distribuicao.paineis().stream()
            .anyMatch(painel -> painel.resultadoVedacaoMadeira() != null);

    atendidos.add("Geometria da parede e das aberturas calculada sem conflitos.");
    if (!pilarSolicitado && !vigaSolicitada)
      atendidos.add("Parede contínua, sem juntas estruturais internas propostas.");
    else if (!pilarSolicitado)
      atendidos.add(
          "Parede mantida como um único trecho preliminar porque não há pilares configurados.");
    else if (distribuicao.quantidadePaineis() > 1)
      atendidos.add(
          "Parede dividida em "
              + distribuicao.quantidadePaineis()
              + " painéis dentro da faixa adotada.");
    else atendidos.add("Comprimento compatível com um único painel no modelo adotado.");

    verificadorConflitosGeometricos.avaliar(
        aberturas, elementosVao, distribuicao, impedimentos, ressalvas, atendidos);

    var avaliacaoRegras = verificadorRegrasTecnicas.avaliar(regras);
    impedimentos.addAll(avaliacaoRegras.impedimentos());
    ressalvas.addAll(avaliacaoRegras.ressalvas());
    atendidos.addAll(avaliacaoRegras.atendidos());

    impedimentos.addAll(verificadorLimitesResistentes.verificar(distribuicao, elementosVao));

    verificadorMateriais.avaliar(estimativa, vedacaoMadeira, impedimentos, ressalvas, atendidos);

    var completude = verificadorCompletude.verificar(distribuicao, vigaSolicitada, pilarSolicitado);
    impedimentos.addAll(completude.impedimentos());
    ressalvas.addAll(completude.ressalvas());
    atendidos.addAll(completude.atendidos());

    return montadorResultado.montar(impedimentos, ressalvas, atendidos);
  }
}
