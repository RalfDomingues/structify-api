package io.github.ralfdomingues.structify.dominio.avaliacao;

import java.util.List;

/** Define o estado e o resumo final a partir dos resultados reunidos na avaliação. */
final class MontadorResultadoAvaliacao {
  AvaliacaoConfiguracao montar(
      List<String> impedimentos, List<String> ressalvas, List<String> atendidos) {
    boolean falhaResistente =
        impedimentos.stream().anyMatch(impedimento -> impedimento.contains("não atende:"));
    EstadoAvaliacao estado =
        !impedimentos.isEmpty()
            ? EstadoAvaliacao.CONFIGURACAO_INADEQUADA
            : !ressalvas.isEmpty()
                ? EstadoAvaliacao.CONFIGURACAO_COM_RESSALVAS
                : EstadoAvaliacao.CONFIGURACAO_COERENTE;
    String titulo =
        switch (estado) {
          case CONFIGURACAO_INADEQUADA ->
              falhaResistente ? "Verificação com erros" : "Configuração inadequada";
          case CONFIGURACAO_COM_RESSALVAS -> "Configuração com ressalvas";
          case CONFIGURACAO_COERENTE -> "Configuração coerente";
        };
    String resumo =
        switch (estado) {
          case CONFIGURACAO_INADEQUADA ->
              falhaResistente
                  ? "A solicitação supera o limite resistente de um ou mais elementos. Isso não representa aprovação estrutural."
                  : "Existem impedimentos que precisam ser corrigidos.";
          case CONFIGURACAO_COM_RESSALVAS ->
              "A análise foi concluída, mas existem pontos que merecem atenção.";
          case CONFIGURACAO_COERENTE ->
              "Nenhum impedimento foi encontrado pelos critérios implementados e aplicáveis a este cenário. Isso não representa aprovação estrutural.";
        };
    return new AvaliacaoConfiguracao(
        estado,
        titulo,
        resumo,
        List.copyOf(impedimentos),
        List.copyOf(ressalvas),
        List.copyOf(atendidos));
  }
}
