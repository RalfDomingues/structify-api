package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;
import java.util.List;

public record Parede(BigDecimal comprimento, BigDecimal altura, BigDecimal espessura) {
  private static final ValidadorEncaixeAberturasParede VALIDADOR_ABERTURAS =
      new ValidadorEncaixeAberturasParede();

  public BigDecimal calcularArea() {
    return comprimento.multiply(altura);
  }

  public BigDecimal calcularVolume() {
    return calcularArea().multiply(espessura);
  }

  public BigDecimal calcularAreaPortas(List<Abertura> aberturas) {
    return calcularAreaPorTipo(aberturas, TipoAbertura.PORTA);
  }

  public BigDecimal calcularAreaJanelas(List<Abertura> aberturas) {
    return calcularAreaPorTipo(aberturas, TipoAbertura.JANELA);
  }

  public BigDecimal calcularAreaAberturas(List<Abertura> aberturas) {
    return aberturas.stream()
        .map(Abertura::calcularAreaTotal)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  public BigDecimal calcularAreaLiquida(List<Abertura> aberturas) {
    return calcularArea().subtract(calcularAreaAberturas(aberturas));
  }

  public BigDecimal calcularVolumeLiquido(List<Abertura> aberturas) {
    return calcularAreaLiquida(aberturas).multiply(espessura);
  }

  public void validarEncaixeAberturas(List<Abertura> aberturas) {
    validarEncaixeAberturas(aberturas, false);
  }

  public void validarEncaixeAberturas(
      List<Abertura> aberturas, boolean possuiElementosLocaisDeAlvenaria) {
    VALIDADOR_ABERTURAS.validar(this, aberturas, possuiElementosLocaisDeAlvenaria);
  }

  private BigDecimal calcularAreaPorTipo(List<Abertura> aberturas, TipoAbertura tipo) {
    return aberturas.stream()
        .filter(abertura -> abertura.tipo() == tipo)
        .map(Abertura::calcularAreaTotal)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }
}
