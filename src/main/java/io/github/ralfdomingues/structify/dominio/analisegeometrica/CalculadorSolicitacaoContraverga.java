package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;

/** Calcula peso próprio e comparação local para a solicitação da contraverga. */
final class CalculadorSolicitacaoContraverga {
  private static final BigDecimal PESO_ESPECIFICO_CONCRETO_ARMADO = new BigDecimal("25");
  private final CalculadoraResistenciaVerga calculadoraResistencia =
      new CalculadoraResistenciaVerga();

  SolicitacaoElementoVao calcular(ElementoVao elemento, Abertura abertura) {
    BigDecimal areaApoio = elemento.comprimento().multiply(elemento.espessuraAdotada());
    BigDecimal volume = areaApoio.multiply(elemento.altura());
    BigDecimal peso = volume.multiply(PESO_ESPECIFICO_CONCRETO_ARMADO);
    BigDecimal pressao = elemento.altura().multiply(PESO_ESPECIFICO_CONCRETO_ARMADO);
    var limite =
        elemento.aplicavel() && elemento.cabeNaParede()
            ? calculadoraResistencia.calcularContraverga(
                abertura.largura(), elemento.espessuraAdotada(), elemento.altura())
            : new ResultadoLimiteCarga(
                "DADOS_INSUFICIENTES",
                null,
                null,
                false,
                "PERFIL_INTERNO_CONTRAVERGA_C20_2X6.3_CA50_VAO_HIPOTETICO",
                "SINAPI AF_03/2024, geometria da contraverga.",
                "A contraverga está fora do recorte geométrico controlado.");
    return new SolicitacaoElementoVao(
        "CONTRAVERGA-SOL-001",
        elemento.aplicavel() && elemento.cabeNaParede(),
        areaApoio,
        pressao,
        peso,
        null,
        null,
        limite,
        "Peso próprio = comprimento "
            + elemento.comprimento()
            + " m × espessura "
            + elemento.espessuraAdotada()
            + " m × altura "
            + elemento.altura()
            + " m × 25 kN/m³ = "
            + peso
            + " kN. Pressão média na base contínua = "
            + peso
            + " kN / "
            + areaApoio
            + " m² = "
            + pressao
            + " kN/m². "
            + "Par de flexão de referência no vão livre "
            + abertura.largura()
            + " m: "
            + "considera apenas o peso próprio no vão e apoios laterais hipotéticos; "
            + "o apoio inferior contínuo real é desconsiderado nessa envoltória.",
        "ABNT NBR 6120:2019, peso específico do concreto armado; geometria da peça calculada.",
        "Peça apoiada continuamente na alvenaria inferior; peso próprio distribuído uniformemente na base.",
        "A comparação numérica cobre apenas flexão vertical por peso próprio em vão livre hipotético. "
            + "Não verifica fissuração do peitoril, pressão no apoio nem ações locais; não se atribui à contraverga a carga da alvenaria acima do vão.");
  }
}
