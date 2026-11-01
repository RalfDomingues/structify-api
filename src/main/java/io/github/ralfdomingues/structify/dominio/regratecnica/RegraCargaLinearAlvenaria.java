package io.github.ralfdomingues.structify.dominio.regratecnica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.util.List;

/** Regra NBR 6120 para ações lineares de paredes de alvenaria. */
public final class RegraCargaLinearAlvenaria {
  public static final String CODIGO = "CARGA_LINEAR_PAREDE_001";
  public static final String VERSAO = "2.4.0";
  private final CalculadoraAcaoAlvenariaPorTrecho calculadora =
      new CalculadoraAcaoAlvenariaPorTrecho();
  private final SeletorReferenciaPesoAlvenaria seletorPeso = new SeletorReferenciaPesoAlvenaria();
  private final MontadorResultadoCargaLinearAlvenaria montadorResultado =
      new MontadorResultadoCargaLinearAlvenaria();

  public ResultadoRegraTecnica avaliar(Parede parede, Material material) {
    return avaliar(parede, material, List.of());
  }

  public ResultadoRegraTecnica avaliar(Parede parede, Material material, List<Abertura> aberturas) {
    ReferenciaPesoAlvenaria referencia = seletorPeso.selecionar(material, parede.espessura());
    if (referencia == null) return montadorResultado.semReferencia(material);

    BigDecimal areaLiquida =
        calculadora.areaLiquida(parede, aberturas, BigDecimal.ZERO, parede.comprimento());
    BigDecimal cargaLinear =
        calculadora.acaoMedia(
            parede, aberturas, referencia.pesoPorArea(), BigDecimal.ZERO, parede.comprimento());
    boolean exata = referencia.diferenca().signum() == 0;
    return montadorResultado.calculada(parede, referencia, areaLiquida, cargaLinear, exata);
  }

  public BigDecimal pesoPorAreaNominal(Parede parede, Material material) {
    ReferenciaPesoAlvenaria referencia = seletorPeso.selecionar(material, parede.espessura());
    return referencia == null ? null : referencia.pesoPorArea();
  }
}
