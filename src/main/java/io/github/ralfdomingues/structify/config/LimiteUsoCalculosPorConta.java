package io.github.ralfdomingues.structify.config;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Limita chamadas de cálculo por conta, sem compartilhar cota entre usuários. */
@Component
public class LimiteUsoCalculosPorConta {
  static final int MAXIMO_CHAMADAS = 240;
  static final int MAXIMO_LOTES = 60;
  static final Duration JANELA = Duration.ofMinutes(1);
  private static final int MAXIMO_CONTAS = 10_000;

  private final Clock relogio;
  private final LinkedHashMap<String, EstadoConta> estados = new LinkedHashMap<>(16, 0.75f, true);

  public LimiteUsoCalculosPorConta() {
    this(Clock.systemUTC());
  }

  LimiteUsoCalculosPorConta(Clock relogio) {
    this.relogio = relogio;
  }

  public synchronized long validar(Authentication autenticacao) {
    return validar(autenticacao, false);
  }

  public synchronized long validarLote(Authentication autenticacao) {
    return validar(autenticacao, true);
  }

  private long validar(Authentication autenticacao, boolean lote) {
    Instant agora = relogio.instant();
    String contaId = autenticacao.getName();
    EstadoConta atual = estados.get(contaId);
    if (atual == null) {
      if (estados.size() >= MAXIMO_CONTAS) estados.remove(estados.keySet().iterator().next());
      atual = new EstadoConta(agora, 0, 0);
    } else if (!agora.isBefore(atual.ultimoPedido().plus(JANELA))) {
      atual = new EstadoConta(agora, 0, 0);
    }

    int chamadas = lote ? atual.lotes() : atual.chamadas();
    int maximo = lote ? MAXIMO_LOTES : MAXIMO_CHAMADAS;
    if (chamadas >= maximo) {
      estados.put(contaId, new EstadoConta(agora, atual.chamadas(), atual.lotes()));
      return JANELA.toSeconds();
    }

    estados.put(
        contaId,
        lote
            ? new EstadoConta(agora, atual.chamadas(), atual.lotes() + 1)
            : new EstadoConta(agora, atual.chamadas() + 1, atual.lotes()));
    return 0;
  }

  private record EstadoConta(Instant ultimoPedido, int chamadas, int lotes) {}
}
