package io.github.ralfdomingues.structify.dominio.avaliacao;

import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Avalia as ressalvas explícitas da configuração geométrica simplificada da Casa de Araucária. */
public final class AvaliadorCasaAraucaria {
  private final VerificadorResistenciaCasaAraucaria verificadorResistencia =
      new VerificadorResistenciaCasaAraucaria();

  public AvaliacaoConfiguracao avaliar(
      BigDecimal comprimento, EstimativaMaterial estimativa, ResultadoCasaAraucaria casa) {
    var impedimentos = new ArrayList<String>();
    var ressalvas = new ArrayList<String>();
    if (casa.paineis().size() == 1 && comprimento.compareTo(new BigDecimal("7")) > 0)
      ressalvas.add(
          "O vão único supera a faixa geométrica preliminar de 7 m; considere esteios intermediários e avaliação estrutural profissional.");
    if (casa.pisoSuperior() != null && casa.pisoSuperior().sobrecargaUsoPorArea().signum() == 0)
      ressalvas.add(
          "Nenhuma sobrecarga de uso foi atribuída ao piso superior; selecione um uso antes de interpretar as reações como cenário de ocupação.");
    if (estimativa.aviso() != null && !estimativa.aviso().isBlank())
      ressalvas.add(estimativa.aviso());
    impedimentos.addAll(verificadorResistencia.verificar(casa));
    boolean coerente = ressalvas.isEmpty();
    boolean semErrosResistentes = impedimentos.isEmpty();
    return new AvaliacaoConfiguracao(
        !semErrosResistentes
            ? EstadoAvaliacao.CONFIGURACAO_INADEQUADA
            : coerente
                ? EstadoAvaliacao.CONFIGURACAO_COERENTE
                : EstadoAvaliacao.CONFIGURACAO_COM_RESSALVAS,
        !semErrosResistentes
            ? "Verificação com erros"
            : coerente ? "Configuração coerente" : "Configuração com ressalvas",
        !semErrosResistentes
            ? "Há elementos cuja solicitação supera o limite resistente calculado. Isso não representa aprovação estrutural."
            : coerente
                ? "Nenhum impedimento foi encontrado pelos critérios implementados e aplicáveis a este cenário. Isso não representa aprovação estrutural."
                : "A análise foi concluída, mas há pontos de atenção nos critérios mapeados.",
        List.copyOf(impedimentos),
        List.copyOf(ressalvas),
        List.of(
            "Vedação, baldrames, frechais e pilares de madeira possuem inventários separados.",
            "Reações das vigas foram transmitidas aos pilares correspondentes.",
            "Hipóteses geométricas e limites de verificação permanecem registrados nas memórias dos elementos."));
  }
}
