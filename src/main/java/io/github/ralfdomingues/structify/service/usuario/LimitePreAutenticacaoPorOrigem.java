package io.github.ralfdomingues.structify.service.usuario;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Limites generosos por endereço de origem para login e criação de contas. */
@Component
public class LimitePreAutenticacaoPorOrigem {
  static final int MAXIMO_LOGINS_POR_MINUTO = 120;
  static final int MAXIMO_CADASTROS_POR_HORA = 120;
  private static final int MAXIMO_ORIGENS = 10_000;
  private static final Duration JANELA_LOGIN = Duration.ofMinutes(1);
  private static final Duration JANELA_CADASTRO = Duration.ofHours(1);

  private final Clock relogio;
  private final LinkedHashMap<String, Contador> logins = new LinkedHashMap<>(16, 0.75f, true);
  private final LinkedHashMap<String, Contador> cadastros = new LinkedHashMap<>(16, 0.75f, true);

  public LimitePreAutenticacaoPorOrigem() {
    this(Clock.systemUTC());
  }

  LimitePreAutenticacaoPorOrigem(Clock relogio) {
    this.relogio = relogio;
  }

  public synchronized void validarLogin(String origem) {
    validar(logins, origem, MAXIMO_LOGINS_POR_MINUTO, JANELA_LOGIN, "login");
  }

  public synchronized void validarCadastro(String origem) {
    validar(cadastros, origem, MAXIMO_CADASTROS_POR_HORA, JANELA_CADASTRO, "cadastro");
  }

  private void validar(
      LinkedHashMap<String, Contador> contadores,
      String origem,
      int maximo,
      Duration janela,
      String operacao) {
    Instant agora = relogio.instant();
    String chave = origem == null || origem.isBlank() ? "origem-desconhecida" : origem;
    Contador contador = contadores.get(chave);
    if (contador == null || !agora.isBefore(contador.inicio().plus(janela))) {
      if (contador == null && contadores.size() >= MAXIMO_ORIGENS)
        contadores.remove(contadores.keySet().iterator().next());
      contadores.put(chave, new Contador(agora, 1));
      return;
    }
    if (contador.quantidade() >= maximo)
      throw new ResponseStatusException(
          HttpStatus.TOO_MANY_REQUESTS,
          "Limite de " + operacao + " por origem atingido; tente novamente mais tarde.");
    contadores.put(chave, new Contador(contador.inicio(), contador.quantidade() + 1));
  }

  private record Contador(Instant inicio, int quantidade) {}
}
