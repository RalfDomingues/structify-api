package io.github.ralfdomingues.structify.dominio.material;

public class MaterialNaoEncontradoException extends RuntimeException {

  public MaterialNaoEncontradoException(String codigoMaterial) {
    super("Material não encontrado: " + codigoMaterial);
  }
}
