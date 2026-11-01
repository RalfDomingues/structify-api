package io.github.ralfdomingues.structify.service.usuario;

public class TrocaSenhaBloqueadaException extends RuntimeException {
  private static final long serialVersionUID = 1L;
  private final long segundosAguardar;

  public TrocaSenhaBloqueadaException(long segundosAguardar) {
    this.segundosAguardar = segundosAguardar;
  }

  public long getSegundosAguardar() {
    return segundosAguardar;
  }
}
