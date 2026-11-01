package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import java.math.BigDecimal;
import java.util.List;

/** Verifica se os dados e a geometria permitem usar a hipótese de faixa tributária da verga. */
final class AvaliadorAplicabilidadeVerga {
  String avaliar(
      ElementoVao elemento,
      Abertura abertura,
      List<Abertura> aberturas,
      BigDecimal topoAlvenaria,
      ResultadoRegraTecnica cargaParede,
      BigDecimal pesoPorAreaNominal) {
    if (!elemento.aplicavel() || !elemento.cabeNaParede())
      return "Peça fora do recorte geométrico controlado.";
    if (cargaParede == null
        || !cargaParede.aplicavel()
        || cargaParede.valor() == null
        || pesoPorAreaNominal == null)
      return "Peso por área da alvenaria indisponível para esta configuração.";
    if (elemento.topo().compareTo(topoAlvenaria) >= 0)
      return "Não há faixa de alvenaria acima da verga e abaixo da laje.";
    for (Abertura outra : aberturas) {
      if (outra == abertura || !outra.possuiPosicaoInformada()) continue;
      boolean cruzaHorizontalmente =
          outra.inicioHorizontal().compareTo(abertura.fimHorizontal()) < 0
              && outra.fimHorizontal().compareTo(abertura.inicioHorizontal()) > 0;
      boolean cruzaFaixaSuperior =
          outra.topo().compareTo(elemento.topo()) > 0 && outra.base().compareTo(topoAlvenaria) < 0;
      if (cruzaHorizontalmente && cruzaFaixaSuperior)
        return "Outra abertura intercepta a faixa de alvenaria acima do vão; a hipótese retangular não se aplica.";
    }
    return null;
  }
}
