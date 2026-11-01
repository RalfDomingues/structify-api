package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Calcula a resistência à flexão da seção fixa adotada para vergas. */
final class CalculadorSecaoVergaConcreto {
  private static final BigDecimal FCK_MPA = new BigDecimal("20");
  private static final BigDecimal FYK_MPA = new BigDecimal("500");
  private static final BigDecimal GAMMA_C = new BigDecimal("1.4");
  private static final BigDecimal GAMMA_S = new BigDecimal("1.15");
  private static final BigDecimal ALFA_C = new BigDecimal("0.85");
  private static final BigDecimal LAMBDA = new BigDecimal("0.8");
  private static final BigDecimal COBRIMENTO_MM = new BigDecimal("20");
  private static final BigDecimal DIAMETRO_MM = new BigDecimal("6.3");
  private static final BigDecimal QUANTIDADE_BARRAS = new BigDecimal("2");
  private static final BigDecimal PESO_ESPECIFICO_CONCRETO = new BigDecimal("25");
  private static final BigDecimal GAMMA_PESO_PROPRIO = new BigDecimal("1.35");
  private static final BigDecimal GAMMA_ALVENARIA = new BigDecimal("1.50");
  private static final int ESCALA = 10;

  ResultadoLimiteCarga calcular(
      BigDecimal vaoLivreM,
      BigDecimal larguraM,
      BigDecimal alturaM,
      BigDecimal cargaAlvenariaCaracteristicaKN) {
    validarPositivo(vaoLivreM, "Vão livre");
    validarPositivo(larguraM, "Largura");
    validarPositivo(alturaM, "Altura");
    if (cargaAlvenariaCaracteristicaKN == null || cargaAlvenariaCaracteristicaKN.signum() < 0)
      throw new IllegalArgumentException("Carga da alvenaria deve ser não negativa");

    BigDecimal b = larguraM.multiply(new BigDecimal("1000"));
    BigDecimal h = alturaM.multiply(new BigDecimal("1000"));
    BigDecimal d =
        h.subtract(COBRIMENTO_MM)
            .subtract(DIAMETRO_MM.divide(new BigDecimal("2"), ESCALA, RoundingMode.HALF_UP));
    if (d.signum() <= 0)
      return incompleto(
          "A altura da seção não acomoda o cobrimento e a armadura do perfil interno.");
    BigDecimal areaBarra =
        BigDecimal.valueOf(Math.PI)
            .multiply(DIAMETRO_MM.pow(2))
            .divide(new BigDecimal("4"), ESCALA, RoundingMode.HALF_UP);
    BigDecimal areaAco = areaBarra.multiply(QUANTIDADE_BARRAS);
    BigDecimal fcd = FCK_MPA.divide(GAMMA_C, ESCALA, RoundingMode.HALF_UP);
    BigDecimal fyd = FYK_MPA.divide(GAMMA_S, ESCALA, RoundingMode.HALF_UP);
    BigDecimal x =
        areaAco
            .multiply(fyd)
            .divide(
                ALFA_C.multiply(fcd).multiply(LAMBDA).multiply(b), ESCALA, RoundingMode.HALF_UP);
    if (x.divide(d, ESCALA, RoundingMode.HALF_UP).compareTo(new BigDecimal("0.45")) > 0)
      return incompleto(
          "O perfil interno de duas barras de 6,3 mm não atende ao limite de ductilidade nesta seção.");
    BigDecimal momentoResistente =
        areaAco
            .multiply(fyd)
            .multiply(d.subtract(x.multiply(new BigDecimal("0.4"))))
            .divide(new BigDecimal("1000000"), ESCALA, RoundingMode.HALF_UP);
    BigDecimal pesoProprioNoVao =
        larguraM.multiply(alturaM).multiply(PESO_ESPECIFICO_CONCRETO).multiply(vaoLivreM);
    BigDecimal cargaSolicitante =
        pesoProprioNoVao
            .multiply(GAMMA_PESO_PROPRIO)
            .add(cargaAlvenariaCaracteristicaKN.multiply(GAMMA_ALVENARIA));
    BigDecimal limite =
        momentoResistente
            .multiply(new BigDecimal("8"))
            .divide(vaoLivreM, ESCALA, RoundingMode.HALF_UP);
    return new ResultadoLimiteCarga(
        "CALCULADO_COMPARAVEL",
        cargaSolicitante,
        limite,
        limite.compareTo(cargaSolicitante) >= 0,
        "PERFIL_INTERNO_VERGA_C20_2X6.3_CA50",
        "ABNT NBR 6118:2023 + Emenda 1:2026, 17.2; SINAPI, Caderno Técnico de Vergas, Contravergas e Fixação de Alvenaria, AF_03/2024, composições e anexos.",
        "Perfil didático fixo: concreto C20, duas barras longitudinais CA-50 de 6,3 mm e cobrimento de 20 mm. O diâmetro do SINAPI é referência orçamentária adotada internamente, não detalhamento de projeto. Limite de flexão simples no vão livre; não verifica cortante, ancoragem, fissuração, flecha, apoio local ou execução.");
  }

  private ResultadoLimiteCarga incompleto(String motivo) {
    return new ResultadoLimiteCarga(
        "DADOS_INSUFICIENTES",
        null,
        null,
        false,
        "PERFIL_INTERNO_VERGA_C20_2X6.3_CA50",
        "ABNT NBR 6118:2023 + Emenda 1:2026; SINAPI AF_03/2024.",
        motivo);
  }

  private void validarPositivo(BigDecimal valor, String nome) {
    if (valor == null || valor.signum() <= 0)
      throw new IllegalArgumentException(nome + " deve ser positivo");
  }
}
