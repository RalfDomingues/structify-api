package io.github.ralfdomingues.structify.dominio.avaliacao;

import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import java.util.List;

/** Converte aplicabilidade e ressalvas da estimativa em mensagens da avaliação. */
final class VerificadorAplicabilidadeMateriais {
  void avaliar(
      EstimativaMaterial estimativa,
      boolean vedacaoMadeira,
      List<String> impedimentos,
      List<String> ressalvas,
      List<String> atendidos) {
    if (!estimativa.aplicavel())
      impedimentos.add("A estimativa de materiais não é aplicável à configuração informada.");
    else if (estimativa.aviso() != null && !estimativa.aviso().isBlank())
      ressalvas.add(estimativa.aviso());
    else atendidos.add("Estimativa de materiais aplicável.");
    if (vedacaoMadeira) {
      atendidos.add(
          "Tábuas, mata-juntas e peso próprio da vedação de madeira calculados por painel.");
      ressalvas.add(
          "A seção de 6 × 1,2 cm das mata-juntas é provisória para a Casa de Araucária; confirme a peça antes de usar o quantitativo para compra.");
    }
  }
}
