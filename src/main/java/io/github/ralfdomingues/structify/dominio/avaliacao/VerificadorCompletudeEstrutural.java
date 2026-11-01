package io.github.ralfdomingues.structify.dominio.avaliacao;

import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Confere se os elementos estruturais solicitados possuem resultados associados. */
final class VerificadorCompletudeEstrutural {
  Resultado verificar(
      ResultadoDistribuicaoEstrutural distribuicao,
      boolean vigaSolicitada,
      boolean pilarSolicitado) {
    List<String> impedimentos = new ArrayList<>();
    List<String> ressalvas = new ArrayList<>();
    List<String> atendidos = new ArrayList<>();
    if (!vigaSolicitada) ressalvas.add("A análise não inclui vigas e pilares pré-dimensionados.");
    else if (distribuicao.paineis().stream().anyMatch(painel -> painel.resultadoViga() == null))
      impedimentos.add("Nem todos os painéis possuem uma viga calculada.");
    else atendidos.add("Todas as vigas possuem cargas, esforços e reações calculados.");

    if (vigaSolicitada && !pilarSolicitado)
      ressalvas.add(
          "A viga foi calculada como um único trecho preliminar, mas não possui pilares configurados para materializar seus apoios.");
    if (pilarSolicitado) {
      if (distribuicao.pilares().stream().anyMatch(pilar -> pilar.resultadoPilar() == null))
        impedimentos.add("Nem todos os pilares propostos possuem seção preliminar calculada.");
      else {
        atendidos.add(
            "Todos os pilares recebem as reações correspondentes e possuem seção preliminar.");
        if (distribuicao.pilares().stream()
            .map(pilar -> pilar.resultadoPilar().menorDimensao())
            .anyMatch(dimensao -> dimensao.compareTo(new BigDecimal("0.19")) < 0))
          ressalvas.add("Há pilares na faixa dimensional excepcional de 14 cm a 18 cm.");
      }
    }

    var avisosViga =
        distribuicao.paineis().stream()
            .map(painel -> painel.resultadoViga())
            .filter(Objects::nonNull)
            .map(viga -> viga.avisoCargaLaje())
            .filter(Objects::nonNull)
            .distinct()
            .toList();
    ressalvas.addAll(avisosViga);
    return new Resultado(List.copyOf(impedimentos), List.copyOf(ressalvas), List.copyOf(atendidos));
  }

  record Resultado(List<String> impedimentos, List<String> ressalvas, List<String> atendidos) {}
}
