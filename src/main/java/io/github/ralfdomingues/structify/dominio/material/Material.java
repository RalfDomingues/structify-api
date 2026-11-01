package io.github.ralfdomingues.structify.dominio.material;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public enum Material {
  BLOCO_CERAMICO(
      "BLOCO_CERAMICO",
      "Bloco cerâmico",
      "un",
      BigDecimal.ZERO,
      new BigDecimal("0.09"),
      SistemaConstrutivo.ALVENARIA),
  BLOCO_CONCRETO(
      "BLOCO_CONCRETO",
      "Bloco de concreto",
      "un",
      BigDecimal.ZERO,
      new BigDecimal("0.09"),
      SistemaConstrutivo.ALVENARIA),
  TABUA_E_MATA_JUNTA(
      "TABUA_E_MATA_JUNTA",
      "Casa de Araucária — vedação de tábuas e mata-juntas",
      "m²",
      BigDecimal.ZERO,
      new BigDecimal("0.10"),
      SistemaConstrutivo.TABUA_E_MATA_JUNTA);

  private final String codigo;
  private final String nome;
  private final String unidadeEstimativa;
  private final BigDecimal percentualPerda;
  private final BigDecimal espessuraNominalMetros;
  private final SistemaConstrutivo sistemaConstrutivo;

  Material(
      String codigo,
      String nome,
      String unidadeEstimativa,
      BigDecimal percentualPerda,
      BigDecimal espessuraNominalMetros,
      SistemaConstrutivo sistemaConstrutivo) {
    this.codigo = codigo;
    this.nome = nome;
    this.unidadeEstimativa = unidadeEstimativa;
    this.percentualPerda = percentualPerda;
    this.espessuraNominalMetros = espessuraNominalMetros;
    this.sistemaConstrutivo = sistemaConstrutivo;
  }

  public static List<Material> listarDisponiveis() {
    return Arrays.asList(values());
  }

  public static Optional<Material> buscarPorCodigo(String codigo) {
    return listarDisponiveis().stream()
        .filter(material -> material.codigo.equals(codigo))
        .findFirst();
  }

  public String codigo() {
    return codigo;
  }

  public String nome() {
    return nome;
  }

  public String unidadeEstimativa() {
    return unidadeEstimativa;
  }

  public BigDecimal percentualPerda() {
    return percentualPerda;
  }

  public BigDecimal espessuraNominalMetros() {
    return espessuraNominalMetros;
  }

  public SistemaConstrutivo sistemaConstrutivo() {
    return sistemaConstrutivo;
  }
}
