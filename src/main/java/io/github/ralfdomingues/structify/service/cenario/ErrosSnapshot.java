package io.github.ralfdomingues.structify.service.cenario;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Centraliza a resposta HTTP usada quando um snapshot persistido é inválido. */
final class ErrosSnapshot {
  private ErrosSnapshot() {}

  static ResponseStatusException invalido(String caminho) {
    return new ResponseStatusException(
        HttpStatus.BAD_REQUEST, "O snapshot do projeto é inválido em " + caminho);
  }
}
