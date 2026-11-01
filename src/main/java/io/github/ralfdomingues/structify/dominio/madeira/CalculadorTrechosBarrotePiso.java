package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Calcula as solicitações do barrote entre cada par de apoios do piso. */
final class CalculadorTrechosBarrotePiso {
  List<CalculadoraPisoMadeira.Trecho> calcular(
      List<BigDecimal> eixosApoio,
      BigDecimal larguraTributaria,
      BigDecimal sobrecarga,
      BigDecimal cargaPermanentePorArea,
      BigDecimal pesoEspecifico,
      BigDecimal larguraBarrote,
      BigDecimal alturaBarrote,
      CalculadoraVigaMadeira calculadoraBarrote) {
    List<CalculadoraPisoMadeira.Trecho> trechos = new ArrayList<>();
    for (int trecho = 1; trecho < eixosApoio.size(); trecho++) {
      BigDecimal inicio = eixosApoio.get(trecho - 1);
      BigDecimal fim = eixosApoio.get(trecho);
      BigDecimal vaoTrecho = fim.subtract(inicio);
      var solicitacao =
          calculadoraBarrote.calcular(
              new CalculadoraVigaMadeira.Entrada(
                  vaoTrecho,
                  larguraBarrote,
                  alturaBarrote,
                  pesoEspecifico,
                  List.of(
                      new CalculadoraVigaMadeira.ParcelaCarga(
                          "ASSOALHO",
                          "Peso próprio das tábuas de assoalho",
                          cargaPermanentePorArea.multiply(larguraTributaria),
                          "PERMANENTE",
                          "q = espessura × peso específico × largura tributária"),
                      new CalculadoraVigaMadeira.ParcelaCarga(
                          "USO",
                          "Sobrecarga de uso",
                          sobrecarga.multiply(larguraTributaria),
                          "VARIAVEL",
                          "q = sobrecarga de uso × largura tributária"))));
      trechos.add(new CalculadoraPisoMadeira.Trecho(inicio, fim, solicitacao));
    }
    return List.copyOf(trechos);
  }
}
