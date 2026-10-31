package io.github.ralfdomingues.structify.service.usuario;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class TentativasLoginLimitadorTest {
    @Test
    void limitaFalhasPorEmailNormalizadoEExpiraOBloqueio() {
        RelogioFalso relogio = new RelogioFalso(Instant.parse("2026-10-27T12:00:00Z"));
        TentativasLoginLimitador limitador = new TentativasLoginLimitador(relogio);

        for (int tentativa = 0; tentativa < 3; tentativa++) {
            assertThat(limitador.segundosAguardar(" Pessoa@Exemplo.com ")).isZero();
            limitador.registrarFalha("Pessoa@Exemplo.com");
        }

        assertThat(limitador.segundosAguardar("pessoa@exemplo.com")).isEqualTo(600);
        assertThat(limitador.segundosAguardar("outra@exemplo.com")).isZero();

        relogio.avancar(Duration.ofMinutes(10));
        assertThat(limitador.segundosAguardar("pessoa@exemplo.com")).isZero();
    }

    @Test
    void loginBemSucedidoLimpaAsFalhasAcumuladas() {
        TentativasLoginLimitador limitador = new TentativasLoginLimitador(
            new RelogioFalso(Instant.parse("2026-10-27T12:00:00Z")));
        for (int tentativa = 0; tentativa < 2; tentativa++) limitador.registrarFalha("pessoa@exemplo.com");

        limitador.registrarSucesso("PESSOA@EXEMPLO.COM");
        for (int tentativa = 0; tentativa < 3; tentativa++) limitador.registrarFalha("pessoa@exemplo.com");

        assertThat(limitador.segundosAguardar("pessoa@exemplo.com")).isEqualTo(600);
    }

    @Test
    void conservaBloqueiosComTrintaContasEmTentativasConcorrentes() throws Exception {
        TentativasLoginLimitador limitador = new TentativasLoginLimitador(
            new RelogioFalso(Instant.parse("2026-10-27T12:00:00Z")));
        var inicio = new CountDownLatch(1);
        try (var trabalhadores = Executors.newFixedThreadPool(30)) {
            List<java.util.concurrent.Future<?>> tarefas = new ArrayList<>();
            for (int conta = 0; conta < 30; conta++) {
                String email = "concorrente-" + conta + "@exemplo.test";
                tarefas.add(trabalhadores.submit(() -> {
                    inicio.await();
                    for (int tentativa = 0; tentativa < 3; tentativa++) limitador.registrarFalha(email);
                    return null;
                }));
            }
            inicio.countDown();
            for (var tarefa : tarefas) tarefa.get(5, TimeUnit.SECONDS);
        }
        for (int conta = 0; conta < 30; conta++)
            assertThat(limitador.segundosAguardar("concorrente-" + conta + "@exemplo.test")).isEqualTo(600);
    }

    private static final class RelogioFalso extends Clock {
        private final AtomicReference<Instant> agora;

        private RelogioFalso(Instant inicial) { agora = new AtomicReference<>(inicial); }
        private void avancar(Duration duracao) { agora.updateAndGet(instante -> instante.plus(duracao)); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return agora.get(); }
    }
}
