package io.github.ralfdomingues.structify.dominio.pilar;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.viga.ParcelaCargaViga;
import io.github.ralfdomingues.structify.dominio.viga.ResultadoViga;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Converte as cargas características das vigas conectadas em ações no pilar. */
final class MontadorAcoesCaracteristicasPilar {
  Resultado montar(List<ResultadoViga> vigas) {
    ResultadoViga referencia = vigas.getFirst();
    List<AcaoCaracteristicaPilar> acoes = new ArrayList<>();
    for (int indiceViga = 0; indiceViga < vigas.size(); indiceViga++) {
      ResultadoViga viga = vigas.get(indiceViga);
      if (viga.fck().compareTo(referencia.fck()) != 0) {
        throw new AnaliseGeometricaInvalidaException(
            "As vigas conectadas ao mesmo pilar devem usar a mesma classe de concreto");
      }
      for (ParcelaCargaViga parcela : viga.parcelasCarga()) {
        BigDecimal reacaoCaracteristica =
            parcela
                .valor()
                .multiply(viga.vao())
                .divide(new BigDecimal("2"), 8, RoundingMode.HALF_UP);
        String sufixoCodigo = vigas.size() == 1 ? "" : "_VIGA_" + (indiceViga + 1);
        String sufixoDescricao = vigas.size() == 1 ? "" : " - viga conectada " + (indiceViga + 1);
        acoes.add(
            new AcaoCaracteristicaPilar(
                parcela.codigo() + sufixoCodigo,
                parcela.descricao() + sufixoDescricao,
                reacaoCaracteristica,
                parcela.natureza()));
      }
    }
    return new Resultado(referencia.fck(), List.copyOf(acoes));
  }

  record Resultado(BigDecimal fck, List<AcaoCaracteristicaPilar> acoes) {}
}
