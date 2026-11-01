package io.github.ralfdomingues.structify.config;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Limita chamadas de cálculo por conta, sem compartilhar cota entre usuários. */
@Component
public class LimiteUsoCalculosPorConta {
  static final int MAXIMO_CHAMADAS = 240;
  static final Duration JANELA = Duration.ofMinutes(1);
  private static final int MAXIMO_CONTAS = 10_000;

  private final Clock relogio;
  private final LinkedHashMap<String, Janela> janelas = new LinkedHashMap<>(16, 0.75f, true);

  public LimiteUsoCalculosPorConta() {
    this(Clock.systemUTC());
  }

  LimiteUsoCalculosPorConta(Clock relogio) {
    this.relogio = relogio;
  }

  public synchronized void validar(Authentication autenticacao) {
    Instant agora = relogio.instant();
    String contaId = autenticacao.getName();
    Janela atual = janelas.get(contaId);
    if (atual == null || !agora.isBefore(atual.inicio().plus(JANELA))) {
      if (atual == null && janelas.size() >= MAXIMO_CONTAS)
        janelas.remove(janelas.keySet().iterator().next());
      janelas.put(contaId, new Janela(agora, 1));
      return;
    }
    if (atual.chamadas() >= MAXIMO_CHAMADAS)
      throw new ResponseStatusException(
          HttpStatus.TOO_MANY_REQUESTS,
          "Limite de análises por conta atingido; tente novamente em instantes.");
    janelas.put(contaId, new Janela(atual.inicio(), atual.chamadas() + 1));
  }

  private record Janela(Instant inicio, int chamadas) {}
}
