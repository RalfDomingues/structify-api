package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Calcula a faixa tributária de alvenaria e a solicitação da verga. */
final class CalculadorSolicitacaoVerga {
  private static final String FONTE =
      "ABNT NBR 6120:2019, Tabela 2, p. 11, coluna sem revestimento; equilíbrio estático de dois apoios equivalentes.";
  private static final String HIPOTESE =
      "Faixa retangular de alvenaria sobre o vão, até a face inferior da laje quando informada; carga uniforme e reações laterais iguais. Não se presume arco de descarga.";
  private static final String LIMITACAO =
      "Parcela do peso nominal da parede já incluída na ação linear global, não carga adicional à viga. A comparação local da verga acrescenta seu peso próprio uma única vez; não inclui laje, cargas concentradas, apoios ou segurança global.";
  private final CalculadoraResistenciaVerga calculadoraResistencia =
      new CalculadoraResistenciaVerga();
  private final AvaliadorAplicabilidadeVerga avaliadorAplicabilidade =
      new AvaliadorAplicabilidadeVerga();

  SolicitacaoElementoVao calcular(
      ElementoVao elemento,
      Abertura abertura,
      List<Abertura> aberturas,
      BigDecimal topoAlvenaria,
      ResultadoRegraTecnica cargaParede,
      BigDecimal pesoPorAreaNominal) {
    String motivo =
        avaliadorAplicabilidade.avaliar(
            elemento, abertura, aberturas, topoAlvenaria, cargaParede, pesoPorAreaNominal);
    if (motivo != null) {
      return new SolicitacaoElementoVao(
          "VERGA-SOL-001",
          false,
          null,
          null,
          null,
          null,
          null,
          new ResultadoLimiteCarga(
              "DADOS_INSUFICIENTES",
              null,
              null,
              false,
              "PERFIL_INTERNO_VERGA_C20_2X6.3_CA50",
              "ABNT NBR 6118:2023 + Emenda 1:2026; SINAPI AF_03/2024.",
              motivo),
          motivo,
          FONTE,
          HIPOTESE,
          LIMITACAO);
    }
    BigDecimal alturaFaixa = topoAlvenaria.subtract(elemento.topo());
    BigDecimal area = abertura.largura().multiply(alturaFaixa);
    BigDecimal pesoPorArea = pesoPorAreaNominal;
    BigDecimal carga = pesoPorArea.multiply(area).setScale(6, RoundingMode.HALF_UP);
    BigDecimal reacao = carga.divide(new BigDecimal("2"));
    var limite =
        calculadoraResistencia.calcular(
            abertura.largura(), elemento.espessuraAdotada(), elemento.altura(), carga);
    return new SolicitacaoElementoVao(
        "VERGA-SOL-001",
        true,
        area,
        pesoPorArea,
        carga,
        reacao,
        reacao,
        limite,
        "Área tributária = largura livre do vão "
            + abertura.largura()
            + " m × altura de alvenaria acima da verga "
            + alturaFaixa
            + " m = "
            + area
            + " m². P = "
            + pesoPorArea
            + " kN/m² × "
            + area
            + " m² = "
            + carga
            + " kN. Apoios laterais: P/2 = "
            + reacao
            + " kN cada; soma = P.",
        FONTE,
        HIPOTESE,
        LIMITACAO);
  }
}
