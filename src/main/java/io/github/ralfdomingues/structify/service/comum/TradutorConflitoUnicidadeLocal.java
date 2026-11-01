package io.github.ralfdomingues.structify.service.comum;

import java.util.function.Supplier;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Converte conflitos de unicidade encontrados ao persistir em respostas HTTP de conflito. */
public final class TradutorConflitoUnicidadeLocal {
  private TradutorConflitoUnicidadeLocal() {}

  public static <T> T executar(Supplier<T> persistencia, String mensagem) {
    try {
      return persistencia.get();
    } catch (DataIntegrityViolationException exception) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, mensagem, exception);
    }
  }
}
