package io.github.ralfdomingues.structify.dominio.estimativa.madeira;

import java.math.BigDecimal;
import java.util.List;

/** Consolida áreas, comprimentos e volumes do inventário físico da vedação. */
final class MontadorResultadoInventarioVedacaoMadeira {
  InventarioVedacaoMadeira.Resultado montar(
      BigDecimal areaTabuas,
      List<GeometriaMadeira.TrechoMataJunta> trechos,
      InventarioVedacaoMadeira.Parametros parametros) {
    BigDecimal metrosMataJuntas =
        trechos.stream()
            .map(trecho -> trecho.topo().subtract(trecho.base()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal volumeTabuas = areaTabuas.multiply(parametros.espessuraTabua());
    BigDecimal volumeMataJuntas =
        metrosMataJuntas
            .multiply(parametros.larguraMataJunta())
            .multiply(parametros.espessuraMataJunta());
    return new InventarioVedacaoMadeira.Resultado(
        areaTabuas,
        metrosMataJuntas,
        volumeTabuas,
        volumeMataJuntas,
        volumeTabuas.add(volumeMataJuntas),
        trechos);
  }
}
