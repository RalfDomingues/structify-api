package io.github.ralfdomingues.structify.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

class LimiteUsoCalculosPorContaTest {
  @Test
  void contaAtingeSuaCotaSemConsumirACotaDeOutra() {
    var limite =
        new LimiteUsoCalculosPorConta(new RelogioFalso(Instant.parse("2026-11-01T12:00:00Z")));
    var contaA = autenticacao("conta-a");
    var contaB = autenticacao("conta-b");

    for (int chamada = 0; chamada < LimiteUsoCalculosPorConta.MAXIMO_CHAMADAS; chamada++)
      limite.validar(contaA);
    assertThatThrownBy(() -> limite.validar(contaA))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("429 TOO_MANY_REQUESTS");
    limite.validar(contaB);
  }

  @Test
  void liberaCotaDepoisDaJanelaDeUmMinuto() {
    var relogio = new RelogioFalso(Instant.parse("2026-11-01T12:00:00Z"));
    var limite = new LimiteUsoCalculosPorConta(relogio);
    var conta = autenticacao("conta-a");

    for (int chamada = 0; chamada < LimiteUsoCalculosPorConta.MAXIMO_CHAMADAS; chamada++)
      limite.validar(conta);
    relogio.avancar(Duration.ofMinutes(1));
    limite.validar(conta);
  }

  private static UsernamePasswordAuthenticationToken autenticacao(String conta) {
    return UsernamePasswordAuthenticationToken.authenticated(conta, null, java.util.List.of());
  }

  private static final class RelogioFalso extends Clock {
    private final AtomicReference<Instant> agora;

    private RelogioFalso(Instant inicial) {
      agora = new AtomicReference<>(inicial);
    }

    private void avancar(Duration duracao) {
      agora.updateAndGet(instante -> instante.plus(duracao));
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return agora.get();
    }
  }
}
