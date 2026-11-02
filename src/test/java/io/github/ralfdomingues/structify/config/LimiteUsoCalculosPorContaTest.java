package io.github.ralfdomingues.structify.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

class LimiteUsoCalculosPorContaTest {
  @Test
  void contaAtingeSuaCotaSemConsumirACotaDeOutra() {
    var limite =
        new LimiteUsoCalculosPorConta(new RelogioFalso(Instant.parse("2026-11-01T12:00:00Z")));
    var contaA = autenticacao("conta-a");
    var contaB = autenticacao("conta-b");

    for (int chamada = 0; chamada < LimiteUsoCalculosPorConta.MAXIMO_CHAMADAS; chamada++)
      assertThat(limite.validar(contaA)).isZero();
    assertThat(limite.validar(contaA)).isBetween(1L, 60L);
    assertThat(limite.validar(contaB)).isZero();
  }

  @Test
  void liberaCotaDepoisDeUmMinutoSemAtividade() {
    var relogio = new RelogioFalso(Instant.parse("2026-11-01T12:00:00Z"));
    var limite = new LimiteUsoCalculosPorConta(relogio);
    var conta = autenticacao("conta-a");

    for (int chamada = 0; chamada < LimiteUsoCalculosPorConta.MAXIMO_CHAMADAS; chamada++)
      limite.validar(conta);
    relogio.avancar(Duration.ofMinutes(1));
    assertThat(limite.validar(conta)).isZero();
  }

  @Test
  void cadaTentativaBloqueadaReiniciaUmMinutoDeInatividade() {
    var relogio = new RelogioFalso(Instant.parse("2026-11-01T12:00:00Z"));
    var limite = new LimiteUsoCalculosPorConta(relogio);
    var conta = autenticacao("conta-a");

    for (int chamada = 0; chamada < LimiteUsoCalculosPorConta.MAXIMO_CHAMADAS; chamada++)
      limite.validar(conta);
    relogio.avancar(Duration.ofSeconds(40));
    assertThat(limite.validar(conta)).isEqualTo(60);
    relogio.avancar(Duration.ofSeconds(40));
    assertThat(limite.validar(conta)).isEqualTo(60);
    relogio.avancar(Duration.ofSeconds(59));
    assertThat(limite.validar(conta)).isEqualTo(60);
    relogio.avancar(Duration.ofSeconds(60));
    assertThat(limite.validar(conta)).isZero();
  }

  @Test
  void limitaOperacoesEmLoteSemConsumirACotaDeChamadasIndividuais() {
    var relogio = new RelogioFalso(Instant.parse("2026-11-01T12:00:00Z"));
    var limite = new LimiteUsoCalculosPorConta(relogio);
    var conta = autenticacao("conta-lote");

    for (int chamada = 0; chamada < LimiteUsoCalculosPorConta.MAXIMO_LOTES; chamada++)
      assertThat(limite.validarLote(conta)).isZero();
    assertThat(limite.validarLote(conta)).isBetween(1L, 60L);
    assertThat(limite.validar(conta)).isZero();
    relogio.avancar(Duration.ofMinutes(1));
    assertThat(limite.validarLote(conta)).isZero();
  }

  @Test
  void qualquerTipoDeRequisicaoReiniciaOPeriodoComumDeInatividade() {
    var relogio = new RelogioFalso(Instant.parse("2026-11-01T12:00:00Z"));
    var limite = new LimiteUsoCalculosPorConta(relogio);
    var conta = autenticacao("conta-mista");

    for (int chamada = 0; chamada < LimiteUsoCalculosPorConta.MAXIMO_CHAMADAS; chamada++)
      limite.validar(conta);
    relogio.avancar(Duration.ofSeconds(40));
    assertThat(limite.validar(conta)).isEqualTo(60);
    relogio.avancar(Duration.ofSeconds(40));
    assertThat(limite.validarLote(conta)).isZero();
    relogio.avancar(Duration.ofSeconds(40));
    assertThat(limite.validar(conta)).isEqualTo(60);
    relogio.avancar(Duration.ofSeconds(60));
    assertThat(limite.validar(conta)).isZero();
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
