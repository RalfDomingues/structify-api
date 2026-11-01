package io.github.ralfdomingues.structify.dominio.estimativa.consolidacao;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoElementoVao;
import io.github.ralfdomingues.structify.dominio.estimativa.ParcelaMaterial;
import java.math.BigDecimal;
import java.util.List;

/** Converte vergas e contravergas aplicáveis em parcelas de materiais SINAPI. */
final class AdicionadorMateriaisVao {
  private static final BigDecimal LITROS_POR_METRO_CUBICO = new BigDecimal("1000");
  private static final String FONTE =
      "SINAPI, Caderno Técnico de Vergas, Contravergas e Fixação de Alvenaria, AF_03/2024, p. 54-67.";
  private final SeletorCoeficientesVaoSinapi seletorCoeficientes =
      new SeletorCoeficientesVaoSinapi();

  void adicionar(List<ElementoVao> elementos, AcumuladorParcelasMateriais acumulador) {
    for (ElementoVao elemento : elementos) {
      if (!elemento.aplicavel() || !elemento.cabeNaParede()) continue;
      CoeficientesVao coeficientes = seletorCoeficientes.selecionar(elemento);
      String origem =
          (elemento.tipoElemento() == TipoElementoVao.VERGA ? "Verga " : "Contraverga ")
              + elemento.indiceAbertura();
      String referencia = FONTE + " Composição " + coeficientes.codigo() + ".";
      BigDecimal volumePeca = elemento.comprimento().multiply(coeficientes.pecaPorMetro());
      acumulador.adicionar(
          "Peça pré-moldada de concreto armado",
          "L",
          new ParcelaMaterial(
              origem,
              volumePeca.multiply(LITROS_POR_METRO_CUBICO),
              "Comprimento "
                  + elemento.comprimento()
                  + " m × "
                  + coeficientes.pecaPorMetro()
                  + " m³/m = "
                  + volumePeca
                  + " m³ × 1000 L/m³. Volume da peça na composição, com aço aproximado incorporado; não é volume de concreto comercial.",
              referencia,
              "Sem acréscimo de perda pelo Structify; a composição é usada como publicada."));
      acumulador.adicionar(
          "Argamassa de assentamento de peças 1:2:9",
          "L",
          new ParcelaMaterial(
              origem,
              elemento
                  .comprimento()
                  .multiply(coeficientes.argamassaPorMetro())
                  .multiply(LITROS_POR_METRO_CUBICO),
              "Comprimento "
                  + elemento.comprimento()
                  + " m × "
                  + coeficientes.argamassaPorMetro()
                  + " m³/m × 1000 L/m³.",
              referencia,
              elemento.tipoElemento() == TipoElementoVao.CONTRAVERGA
                  ? "Perda incorporada no coeficiente SINAPI; sem acréscimo adicional."
                  : "Perda não confirmada separadamente na composição da verga; sem acréscimo pelo Structify."));
    }
  }
}
