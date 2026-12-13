package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Monta vigas e pilares do inventário na ordem usada pelas análises estruturais. */
final class MontadorPecasInventarioMadeira {
  List<InventarioEstruturaMadeira.Peca> montar(
      List<BigDecimal> eixos, BigDecimal altura, InventarioEstruturaMadeira.Parametros parametros) {
    int quantidadePaineis = eixos.size() - 1;
    List<InventarioEstruturaMadeira.Peca> pecas = new ArrayList<>();
    for (int indice = 0; indice < quantidadePaineis; indice++) {
      BigDecimal inicio = eixos.get(indice);
      BigDecimal fim = eixos.get(indice + 1);
      pecas.add(
          criarViga(
              InventarioEstruturaMadeira.TipoPeca.BALDRAME,
              indice + 1,
              inicio,
              fim,
              parametros,
              parametros.larguraViga(),
              parametros.alturaViga()));
      pecas.add(
          criarViga(
              InventarioEstruturaMadeira.TipoPeca.FRECHAL,
              indice + 1,
              inicio,
              fim,
              parametros,
              parametros.larguraFrechal(indice + 1),
              parametros.alturaFrechal(indice + 1)));
    }
    for (int indice = 0; indice <= quantidadePaineis; indice++) {
      BigDecimal eixo = eixos.get(indice);
      BigDecimal largura = parametros.larguraPilar(indice + 1);
      BigDecimal profundidade =
          parametros.largurasPilares().isEmpty() ? parametros.profundidadePilar() : largura;
      BigDecimal volume = altura.multiply(largura).multiply(profundidade);
      pecas.add(
          new InventarioEstruturaMadeira.Peca(
              InventarioEstruturaMadeira.TipoPeca.PILAR,
              indice + 1,
              eixo,
              eixo,
              BigDecimal.ZERO,
              altura,
              largura,
              profundidade,
              volume,
              volume.multiply(parametros.pesoEspecifico())));
    }
    return List.copyOf(pecas);
  }

  private InventarioEstruturaMadeira.Peca criarViga(
      InventarioEstruturaMadeira.TipoPeca tipo,
      int indice,
      BigDecimal inicio,
      BigDecimal fim,
      InventarioEstruturaMadeira.Parametros parametros,
      BigDecimal largura,
      BigDecimal altura) {
    BigDecimal comprimento = fim.subtract(inicio);
    BigDecimal volume = comprimento.multiply(largura).multiply(altura);
    return new InventarioEstruturaMadeira.Peca(
        tipo,
        indice,
        inicio,
        fim,
        comprimento,
        BigDecimal.ZERO,
        largura,
        altura,
        volume,
        volume.multiply(parametros.pesoEspecifico()));
  }
}
