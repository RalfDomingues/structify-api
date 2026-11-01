package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.estimativa.madeira.InventarioVedacaoMadeira;
import io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria;
import java.math.BigDecimal;
import java.util.List;

/** Soma área, comprimentos e volumes de vedação de todos os painéis. */
final class AgregadorInventarioVedacaoPaineis {
  InventarioVedacaoMadeira.Resultado agregar(ResultadoCasaAraucaria casa) {
    BigDecimal area = BigDecimal.ZERO;
    BigDecimal metros = BigDecimal.ZERO;
    BigDecimal volumeTabuas = BigDecimal.ZERO;
    BigDecimal volumeMataJuntas = BigDecimal.ZERO;
    for (var painel : casa.paineis()) {
      var vedacao = painel.vedacao();
      area = area.add(vedacao.areaTabuas());
      metros = metros.add(vedacao.metrosMataJuntas());
      volumeTabuas = volumeTabuas.add(vedacao.volumeTabuas());
      volumeMataJuntas = volumeMataJuntas.add(vedacao.volumeMataJuntas());
    }
    return new InventarioVedacaoMadeira.Resultado(
        area,
        metros,
        volumeTabuas,
        volumeMataJuntas,
        volumeTabuas.add(volumeMataJuntas),
        List.of());
  }
}
