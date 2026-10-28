package io.github.ralfdomingues.structify.service.usuario;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import org.springframework.stereotype.Component;

/** Limite process-local por e-mail normalizado, sem depender de cabeçalhos de proxy. */
@Component
public class TentativasLoginLimitador {
    static final int FALHAS_ATE_BLOQUEIO = 3;
    static final Duration JANELA = Duration.ofMinutes(15);
    static final Duration DURACAO_BLOQUEIO = Duration.ofMinutes(10);
    private static final int MAXIMO_CHAVES = 10_000;

    private final Clock relogio;
    private final LinkedHashMap<String, Estado> estados = new LinkedHashMap<>(16, 0.75f, true);

    public TentativasLoginLimitador() { this(Clock.systemUTC()); }

    TentativasLoginLimitador(Clock relogio) { this.relogio = relogio; }

    public synchronized long segundosAguardar(String email) {
        Instant agora = relogio.instant();
        String chave = chave(email);
        Estado estado = estados.get(chave);
        if (estado != null && expirado(estado, agora)) {
            estados.remove(chave);
            estado = null;
        }
        if (estado == null || estado.bloqueadoAte() == null) return 0;
        long milissegundos = Duration.between(agora, estado.bloqueadoAte()).toMillis();
        return Math.max(1, (milissegundos + 999) / 1000);
    }

    public synchronized void registrarFalha(String email) {
        Instant agora = relogio.instant();
        String chave = chave(email);
        Estado atual = estados.get(chave);
        if (atual != null && expirado(atual, agora)) {
            estados.remove(chave);
            atual = null;
        }
        int falhas = atual == null ? 1 : atual.falhas() + 1;
        Instant inicio = atual == null ? agora : atual.inicioJanela();
        Instant bloqueadoAte = falhas >= FALHAS_ATE_BLOQUEIO ? agora.plus(DURACAO_BLOQUEIO) : null;

        if (atual == null && estados.size() >= MAXIMO_CHAVES) {
            // O mapa é access-order: remove a chave menos recentemente consultada em O(1).
            // Entradas expiradas são removidas quando voltam a ser consultadas.
            String menosRecente = estados.keySet().iterator().next();
            estados.remove(menosRecente);
        }
        estados.put(chave, new Estado(falhas, inicio, bloqueadoAte));
    }

    public synchronized void registrarSucesso(String email) {
        estados.remove(chave(email));
    }

    private boolean expirado(Estado estado, Instant agora) {
        return !agora.isBefore(estado.inicioJanela().plus(JANELA))
            || estado.bloqueadoAte() != null && !agora.isBefore(estado.bloqueadoAte());
    }

    private String chave(String email) { return ContaService.normalizarEmail(email); }

    private record Estado(int falhas, Instant inicioJanela, Instant bloqueadoAte) { }
}
