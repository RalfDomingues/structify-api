package io.github.ralfdomingues.structify.dominio.regratecnica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.util.List;

/** Fachada temporária que seleciona a regra de ação do sistema construtivo. */
public class RegraCargaLinearParede {
  public static final String CODIGO = RegraCargaLinearAlvenaria.CODIGO;
  public static final String VERSAO = RegraCargaLinearAlvenaria.VERSAO;
  private final RegraCargaLinearAlvenaria alvenaria = new RegraCargaLinearAlvenaria();
  private final RegraCargaLinearMadeira madeira = new RegraCargaLinearMadeira();

  public ResultadoRegraTecnica avaliar(Parede parede, Material material) {
    return avaliar(parede, material, List.of());
  }

  public ResultadoRegraTecnica avaliar(Parede parede, Material material, List<Abertura> aberturas) {
    return material == Material.TABUA_E_MATA_JUNTA
        ? madeira.avaliar(parede, aberturas)
        : alvenaria.avaliar(parede, material, aberturas);
  }

  /** Peso por área nominal publicado para uso na regra de solicitações dos vãos. */
  public BigDecimal pesoPorAreaNominal(Parede parede, Material material) {
    return alvenaria.pesoPorAreaNominal(parede, material);
  }
}
