package io.github.ralfdomingues.structify.dominio.avaliacao;

import io.github.ralfdomingues.structify.dominio.regratecnica.NivelResultadoRegra;
import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import java.util.ArrayList;
import java.util.List;

/** Classifica os resultados das regras técnicas para inclusão na avaliação de configuração. */
final class VerificadorRegrasTecnicas {
  Resultado avaliar(List<ResultadoRegraTecnica> regras) {
    List<String> impedimentos = new ArrayList<>();
    List<String> ressalvas = new ArrayList<>();
    List<String> atendidos = new ArrayList<>();
    for (ResultadoRegraTecnica regra : regras) {
      // Uma verificação ainda indisponível não torna a geometria informada incoerente.
      if ("RESISTENCIA_PAREDE_001".equals(regra.codigoRegra())) continue;
      if (regra.nivel() == NivelResultadoRegra.ALERTA
          || regra.nivel() == NivelResultadoRegra.ENTRADA_INVALIDA)
        impedimentos.add(regra.nome() + ": " + regra.mensagem());
      else if (regra.nivel() == NivelResultadoRegra.ATENCAO)
        ressalvas.add(regra.nome() + ": " + regra.mensagem());
      else if (!regra.aplicavel()) impedimentos.add(regra.nome() + ": " + regra.mensagem());
      else atendidos.add(regra.nome() + " calculada.");
    }
    return new Resultado(List.copyOf(impedimentos), List.copyOf(ressalvas), List.copyOf(atendidos));
  }

  record Resultado(List<String> impedimentos, List<String> ressalvas, List<String> atendidos) {}
}
