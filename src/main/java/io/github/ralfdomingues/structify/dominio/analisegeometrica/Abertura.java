package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;

public record Abertura(
    TipoAbertura tipo,
    BigDecimal largura,
    BigDecimal altura,
    Integer quantidade,
    BigDecimal centroHorizontal,
    BigDecimal distanciaPiso) {

  public Abertura(TipoAbertura tipo, BigDecimal largura, BigDecimal altura, Integer quantidade) {
    this(tipo, largura, altura, quantidade, null, null);
  }

  public boolean possuiPosicaoInformada() {
    return centroHorizontal != null;
  }

  public BigDecimal inicioHorizontal() {
    return centroHorizontal.subtract(largura.divide(BigDecimal.valueOf(2)));
  }

  public BigDecimal fimHorizontal() {
    return centroHorizontal.add(largura.divide(BigDecimal.valueOf(2)));
  }

  public BigDecimal base() {
    return tipo == TipoAbertura.PORTA ? BigDecimal.ZERO : distanciaPiso;
  }

  public BigDecimal topo() {
    return base().add(altura);
  }

  public BigDecimal calcularAreaTotal() {
    return largura.multiply(altura).multiply(BigDecimal.valueOf(quantidade));
  }
}
