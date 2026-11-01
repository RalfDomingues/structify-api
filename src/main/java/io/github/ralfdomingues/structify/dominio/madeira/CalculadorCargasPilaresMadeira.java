package io.github.ralfdomingues.structify.dominio.madeira;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Agrega reações dos baldrames/frechais nos pilares e compara a solicitação axial. */
final class CalculadorCargasPilaresMadeira {
  private final AvaliadorLimitePilarMadeira avaliadorLimite = new AvaliadorLimitePilarMadeira();

  Resultado calcular(
      List<InventarioEstruturaMadeira.Peca> pilares,
      List<CalculadoraVigaMadeira.Resultado> baldrames,
      List<CalculadoraVigaMadeira.Resultado> frechais) {
    List<BigDecimal> cargas = new ArrayList<>();
    List<ResultadoLimiteCarga> limites = new ArrayList<>();
    for (int indice = 0; indice < pilares.size(); indice++) {
      BigDecimal carga = pilares.get(indice).pesoProprio();
      BigDecimal permanente = pilares.get(indice).pesoProprio();
      BigDecimal variavel = BigDecimal.ZERO;
      if (indice > 0) {
        var baldrame = baldrames.get(indice - 1);
        var frechal = frechais.get(indice - 1);
        carga = carga.add(baldrame.reacaoApoioB()).add(frechal.reacaoApoioB());
        permanente =
            permanente.add(baldrame.reacaoApoioB()).add(frechal.reacaoPermanenteCaracteristica());
        variavel = variavel.add(frechal.reacaoVariavelCaracteristica());
      }
      if (indice < baldrames.size()) {
        var baldrame = baldrames.get(indice);
        var frechal = frechais.get(indice);
        carga = carga.add(baldrame.reacaoApoioA()).add(frechal.reacaoApoioA());
        permanente =
            permanente.add(baldrame.reacaoApoioA()).add(frechal.reacaoPermanenteCaracteristica());
        variavel = variavel.add(frechal.reacaoVariavelCaracteristica());
      }
      cargas.add(carga);
      limites.add(avaliadorLimite.avaliar(indice, pilares, frechais, permanente, variavel));
    }
    return new Resultado(List.copyOf(cargas), List.copyOf(limites));
  }

  record Resultado(List<BigDecimal> cargas, List<ResultadoLimiteCarga> limites) {}
}
