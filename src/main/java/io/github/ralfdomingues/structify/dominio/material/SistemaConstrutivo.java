package io.github.ralfdomingues.structify.dominio.material;

public enum SistemaConstrutivo {
  ALVENARIA("Alvenaria"),
  TABUA_E_MATA_JUNTA("Casa de Araucária — uma camada de tábuas e mata-juntas internas e externas");

  private final String nome;

  SistemaConstrutivo(String nome) {
    this.nome = nome;
  }

  public String nome() {
    return nome;
  }
}
