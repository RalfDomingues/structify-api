package io.github.ralfdomingues.structify.dominio.estimativa.consolidacao;

import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.PainelParede;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.PilarDistribuido;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import io.github.ralfdomingues.structify.dominio.estimativa.VolumeGeometricoSemComposicao;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import java.util.ArrayList;
import java.util.List;

/** Calcula volumes geométricos de elementos sem composição de material controlada. */
final class CalculadorVolumesGeometricosSemComposicao {
  List<VolumeGeometricoSemComposicao> calcular(
      ResultadoDistribuicaoEstrutural distribuicao, EntradaViga entradaViga) {
    List<VolumeGeometricoSemComposicao> volumes = new ArrayList<>();
    for (PainelParede painel : distribuicao.paineis()) {
      if (painel.resultadoViga() == null) continue;
      var viga = painel.resultadoViga();
      volumes.add(
          new VolumeGeometricoSemComposicao(
              "Viga " + painel.indice(),
              viga.vao().multiply(viga.largura()).multiply(viga.alturaAdotada()),
              "Vão × largura × altura adotada; armadura e formas não quantificadas."));
    }
    for (PilarDistribuido distribuido : distribuicao.pilares()) {
      if (distribuido.resultadoPilar() == null) continue;
      var pilar = distribuido.resultadoPilar();
      volumes.add(
          new VolumeGeometricoSemComposicao(
              "Pilar " + distribuido.indice(),
              pilar.areaAdotada().multiply(pilar.alturaLivre()),
              "Área adotada × altura livre; armadura e formas não quantificadas."));
    }
    if (entradaViga != null
        && entradaViga.areaInfluenciaLaje() != null
        && entradaViga.espessuraLaje() != null) {
      volumes.add(
          new VolumeGeometricoSemComposicao(
              "Laje (faixa de influência)",
              entradaViga.areaInfluenciaLaje().multiply(entradaViga.espessuraLaje()),
              "Área de influência × espessura; faixa de laje informada, armadura e formas não quantificadas."));
    }
    return List.copyOf(volumes);
  }
}
