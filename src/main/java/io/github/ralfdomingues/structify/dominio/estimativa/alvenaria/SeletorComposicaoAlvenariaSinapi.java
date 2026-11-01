package io.github.ralfdomingues.structify.dominio.estimativa.alvenaria;

import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Comparator;

/** Aplica os critérios SINAPI de área, presença de vãos e espessura de referência. */
final class SeletorComposicaoAlvenariaSinapi {
  private SeletorComposicaoAlvenariaSinapi() {}

  static ComposicaoAlvenariaSinapi selecionar(
      Material material, BigDecimal areaLiquida, boolean comVaos, BigDecimal espessuraInformada) {
    boolean areaMenorQueSeis = areaLiquida.compareTo(ComposicaoAlvenariaSinapi.limiteArea()) < 0;
    return Arrays.stream(ComposicaoAlvenariaSinapi.values())
        .filter(composicao -> composicao.materialComposicao() == material)
        .filter(composicao -> composicao.areaMenorQueSeis() == areaMenorQueSeis)
        .filter(composicao -> composicao.possuiVaos() == comVaos)
        .min(criterioMaisProximaSubindoNoEmpate(espessuraInformada))
        .orElseThrow(
            () ->
                new IllegalArgumentException(
                    "Não existe composição SINAPI controlada para o material informado"));
  }

  private static Comparator<ComposicaoAlvenariaSinapi> criterioMaisProximaSubindoNoEmpate(
      BigDecimal espessuraInformada) {
    // Em distâncias iguais, adota a maior referência SINAPI, conforme decisão do produto.
    return Comparator.comparing(
            (ComposicaoAlvenariaSinapi composicao) ->
                composicao.espessuraReferencia().subtract(espessuraInformada).abs())
        .thenComparing(ComposicaoAlvenariaSinapi::espessuraReferencia, Comparator.reverseOrder());
  }
}
