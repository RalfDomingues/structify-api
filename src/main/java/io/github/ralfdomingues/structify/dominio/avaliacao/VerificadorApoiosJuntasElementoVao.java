package io.github.ralfdomingues.structify.dominio.avaliacao;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import java.math.BigDecimal;
import java.util.List;

/** Verifica afastamento do elemento local em relação a pilares e juntas estruturais. */
final class VerificadorApoiosJuntasElementoVao {
  private static final BigDecimal AFASTAMENTO_ELEMENTO_ATE_PILAR = new BigDecimal("0.05");

  void avaliar(
      ElementoVao elemento,
      String identificacao,
      ResultadoDistribuicaoEstrutural distribuicao,
      List<String> impedimentos,
      List<String> atendidos) {
    boolean conflitaComApoio =
        distribuicao.pilares().stream()
            .anyMatch(
                pilar ->
                    sobrepoeHorizontalmente(
                        elemento.inicioHorizontal().subtract(AFASTAMENTO_ELEMENTO_ATE_PILAR),
                        elemento.fimHorizontal().add(AFASTAMENTO_ELEMENTO_ATE_PILAR),
                        pilar.inicioHorizontal(),
                        pilar.fimHorizontal()));
    boolean conflitaComJunta =
        distribuicao.paineis().stream()
            .limit(Math.max(0, distribuicao.paineis().size() - 1L))
            .anyMatch(
                painel ->
                    painel.fim().compareTo(elemento.inicioHorizontal()) > 0
                        && painel.fim().compareTo(elemento.fimHorizontal()) < 0);
    if (conflitaComApoio || conflitaComJunta)
      impedimentos.add(
          identificacao
              + " não preserva os 5 cm até um apoio ou ocupa uma junta; mova a abertura ou revise a distribuição estrutural.");
    else
      atendidos.add(
          identificacao
              + " pré-dimensionada geometricamente sem conflito com os apoios propostos.");
  }

  private boolean sobrepoeHorizontalmente(
      BigDecimal inicioA, BigDecimal fimA, BigDecimal inicioB, BigDecimal fimB) {
    return inicioA.compareTo(fimB) < 0 && fimA.compareTo(inicioB) > 0;
  }
}
