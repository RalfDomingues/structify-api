package io.github.ralfdomingues.structify.service.usuario;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class LimitePreAutenticacaoPorOrigemTest {
  @Test
  void aplicaLimiteDeLoginSeparadoPorOrigem() {
    var limite =
        new LimitePreAutenticacaoPorOrigem(new RelogioFalso(Instant.parse("2026-11-01T12:00:00Z")));

    for (int pedido = 0; pedido < LimitePreAutenticacaoPorOrigem.MAXIMO_LOGINS_POR_MINUTO; pedido++)
      limite.validarLogin("198.51.100.1");
    assertThatThrownBy(() -> limite.validarLogin("198.51.100.1"))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("429 TOO_MANY_REQUESTS");
    limite.validarLogin("198.51.100.2");
  }

  @Test
  void aplicaLimiteDeCadastroEReabreAJanelaDepoisDeUmaHora() {
    var relogio = new RelogioFalso(Instant.parse("2026-11-01T12:00:00Z"));
    var limite = new LimitePreAutenticacaoPorOrigem(relogio);

    for (int pedido = 0;
        pedido < LimitePreAutenticacaoPorOrigem.MAXIMO_CADASTROS_POR_HORA;
        pedido++) limite.validarCadastro("198.51.100.1");
    assertThatThrownBy(() -> limite.validarCadastro("198.51.100.1"))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("429 TOO_MANY_REQUESTS");
    limite.validarLogin("198.51.100.1");
    relogio.avancar(Duration.ofHours(1));
    limite.validarCadastro("198.51.100.1");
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
