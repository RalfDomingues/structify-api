package io.github.ralfdomingues.structify.dominio.estimativa.alvenaria;

import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Composicoes controladas do Caderno Tecnico SINAPI do Grupo Alvenaria de vedacao - Lote 1. O
 * recorte adota argamassa 1:2:8 com preparo em betoneira. Os coeficientes de blocos ja consideram
 * perdas por entulho e transporte.
 */
public enum ComposicaoAlvenariaSinapi {
  CONCRETO_9_MENOR_SEM(
      Material.BLOCO_CONCRETO,
      "0.09",
      true,
      false,
      "87447",
      "15",
      "9 x 19 x 39 cm",
      "13.3500",
      "0.0088"),
  CONCRETO_9_MAIOR_SEM(
      Material.BLOCO_CONCRETO,
      "0.09",
      false,
      false,
      "87453",
      "33",
      "9 x 19 x 39 cm",
      "13.3500",
      "0.0088"),
  CONCRETO_9_MENOR_COM(
      Material.BLOCO_CONCRETO,
      "0.09",
      true,
      true,
      "87459",
      "51",
      "9 x 19 x 39 cm",
      "13.6000",
      "0.0088"),
  CONCRETO_9_MAIOR_COM(
      Material.BLOCO_CONCRETO,
      "0.09",
      false,
      true,
      "87465",
      "69",
      "9 x 19 x 39 cm",
      "13.6000",
      "0.0088"),
  CONCRETO_14_MENOR_SEM(
      Material.BLOCO_CONCRETO,
      "0.14",
      true,
      false,
      "87449",
      "21",
      "14 x 19 x 39 cm",
      "13.3500",
      "0.0103"),
  CONCRETO_14_MAIOR_SEM(
      Material.BLOCO_CONCRETO,
      "0.14",
      false,
      false,
      "87455",
      "39",
      "14 x 19 x 39 cm",
      "13.3500",
      "0.0103"),
  CONCRETO_14_MENOR_COM(
      Material.BLOCO_CONCRETO,
      "0.14",
      true,
      true,
      "87461",
      "57",
      "14 x 19 x 39 cm",
      "13.6000",
      "0.0103"),
  CONCRETO_14_MAIOR_COM(
      Material.BLOCO_CONCRETO,
      "0.14",
      false,
      true,
      "87467",
      "75",
      "14 x 19 x 39 cm",
      "13.6000",
      "0.0103"),
  CONCRETO_19_MENOR_SEM(
      Material.BLOCO_CONCRETO,
      "0.19",
      true,
      false,
      "87451",
      "27",
      "19 x 19 x 39 cm",
      "13.3500",
      "0.0129"),
  CONCRETO_19_MAIOR_SEM(
      Material.BLOCO_CONCRETO,
      "0.19",
      false,
      false,
      "87457",
      "45",
      "19 x 19 x 39 cm",
      "13.3500",
      "0.0129"),
  CONCRETO_19_MENOR_COM(
      Material.BLOCO_CONCRETO,
      "0.19",
      true,
      true,
      "87463",
      "63",
      "19 x 19 x 39 cm",
      "13.6000",
      "0.0129"),
  CONCRETO_19_MAIOR_COM(
      Material.BLOCO_CONCRETO,
      "0.19",
      false,
      true,
      "87469",
      "81",
      "19 x 19 x 39 cm",
      "13.6000",
      "0.0129"),
  CERAMICO_9_MENOR_SEM(
      Material.BLOCO_CERAMICO,
      "0.09",
      true,
      false,
      "87495",
      "159",
      "9 x 19 x 19 cm",
      "27.9300",
      "0.0098"),
  CERAMICO_9_MAIOR_SEM(
      Material.BLOCO_CERAMICO,
      "0.09",
      false,
      false,
      "87503",
      "183",
      "9 x 19 x 19 cm",
      "27.9300",
      "0.0098"),
  CERAMICO_9_MENOR_COM(
      Material.BLOCO_CERAMICO,
      "0.09",
      true,
      true,
      "87511",
      "207",
      "9 x 19 x 19 cm",
      "28.3100",
      "0.0098"),
  CERAMICO_9_MAIOR_COM(
      Material.BLOCO_CERAMICO,
      "0.09",
      false,
      true,
      "87519",
      "231",
      "9 x 19 x 19 cm",
      "28.3100",
      "0.0098"),
  CERAMICO_115_MENOR_SEM(
      Material.BLOCO_CERAMICO,
      "0.115",
      true,
      false,
      "01.PARE.ALVE.026/01",
      "165",
      "11,5 x 19 x 19 cm",
      "27.9300",
      "0.0125"),
  CERAMICO_115_MAIOR_SEM(
      Material.BLOCO_CERAMICO,
      "0.115",
      false,
      false,
      "01.PARE.ALVE.030/01",
      "189",
      "11,5 x 19 x 19 cm",
      "27.9300",
      "0.0125"),
  CERAMICO_115_MENOR_COM(
      Material.BLOCO_CERAMICO,
      "0.115",
      true,
      true,
      "01.PARE.ALVE.034/01",
      "213",
      "11,5 x 19 x 19 cm",
      "28.3100",
      "0.0125"),
  CERAMICO_115_MAIOR_COM(
      Material.BLOCO_CERAMICO,
      "0.115",
      false,
      true,
      "01.PARE.ALVE.038/01",
      "237",
      "11,5 x 19 x 19 cm",
      "28.3100",
      "0.0125"),
  CERAMICO_14_MENOR_SEM(
      Material.BLOCO_CERAMICO,
      "0.14",
      true,
      false,
      "87501",
      "177",
      "14 x 9 x 19 cm",
      "55.8500",
      "0.0135"),
  CERAMICO_14_MAIOR_SEM(
      Material.BLOCO_CERAMICO,
      "0.14",
      false,
      false,
      "87509",
      "201",
      "14 x 9 x 19 cm",
      "55.8500",
      "0.0135"),
  CERAMICO_14_MENOR_COM(
      Material.BLOCO_CERAMICO,
      "0.14",
      true,
      true,
      "87517",
      "225",
      "14 x 9 x 19 cm",
      "56.6200",
      "0.0135"),
  CERAMICO_14_MAIOR_COM(
      Material.BLOCO_CERAMICO,
      "0.14",
      false,
      true,
      "87525",
      "249",
      "14 x 9 x 19 cm",
      "56.6200",
      "0.0135");

  private static final BigDecimal LIMITE_AREA = new BigDecimal("6.00");

  private final Material material;
  private final BigDecimal espessuraReferencia;
  private final boolean areaMenorQueSeis;
  private final boolean comVaos;
  private final String codigoSinapi;
  private final String paginaImpressa;
  private final String dimensoesBloco;
  private final BigDecimal blocosPorMetroQuadrado;
  private final BigDecimal argamassaPorMetroQuadrado;

  ComposicaoAlvenariaSinapi(
      Material material,
      String espessuraReferencia,
      boolean areaMenorQueSeis,
      boolean comVaos,
      String codigoSinapi,
      String paginaImpressa,
      String dimensoesBloco,
      String blocosPorMetroQuadrado,
      String argamassaPorMetroQuadrado) {
    this.material = material;
    this.espessuraReferencia = new BigDecimal(espessuraReferencia);
    this.areaMenorQueSeis = areaMenorQueSeis;
    this.comVaos = comVaos;
    this.codigoSinapi = codigoSinapi;
    this.paginaImpressa = paginaImpressa;
    this.dimensoesBloco = dimensoesBloco;
    this.blocosPorMetroQuadrado = new BigDecimal(blocosPorMetroQuadrado);
    this.argamassaPorMetroQuadrado = new BigDecimal(argamassaPorMetroQuadrado);
  }

  public static ComposicaoAlvenariaSinapi selecionar(
      Material material, BigDecimal areaLiquida, boolean comVaos, BigDecimal espessuraInformada) {
    return SeletorComposicaoAlvenariaSinapi.selecionar(
        material, areaLiquida, comVaos, espessuraInformada);
  }

  public static List<BigDecimal> espessurasReferencia(Material material) {
    return Arrays.stream(values())
        .filter(composicao -> composicao.materialComposicao() == material)
        .map(ComposicaoAlvenariaSinapi::espessuraReferencia)
        .distinct()
        .sorted(Comparator.naturalOrder())
        .toList();
  }

  Material materialComposicao() {
    return material;
  }

  boolean areaMenorQueSeis() {
    return areaMenorQueSeis;
  }

  boolean possuiVaos() {
    return comVaos;
  }

  static BigDecimal limiteArea() {
    return LIMITE_AREA;
  }

  public String codigoSinapi() {
    return codigoSinapi;
  }

  public BigDecimal espessuraReferencia() {
    return espessuraReferencia;
  }

  public String dimensoesBloco() {
    return dimensoesBloco;
  }

  public String paginaImpressa() {
    return paginaImpressa;
  }

  public BigDecimal blocosPorMetroQuadrado() {
    return blocosPorMetroQuadrado;
  }

  public BigDecimal argamassaPorMetroQuadrado() {
    return argamassaPorMetroQuadrado;
  }
}
