package io.github.ralfdomingues.structify.dominio.estimativa.consolidacao;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoElementoVao;

final class SeletorCoeficientesVaoSinapi {
  CoeficientesVao selecionar(ElementoVao elemento) {
    boolean verga = elemento.tipoElemento() == TipoElementoVao.VERGA;
    return switch (elemento.espessuraAdotada().stripTrailingZeros().toPlainString()) {
      case "0.1" -> new CoeficientesVao(verga ? "105037" : "105040", "0.010", "0.0013");
      case "0.15" -> new CoeficientesVao(verga ? "105036" : "105039", "0.015", "0.0015");
      case "0.2" -> new CoeficientesVao(verga ? "105035" : "105038", "0.021", "0.0019");
      default ->
          throw new IllegalArgumentException("Espessura de peça sem composição SINAPI controlada");
    };
  }
}
