package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;

/** Avalia a hipótese conservadora de flexão vertical da contraverga no vão livre. */
final class CalculadoraResistenciaContraverga {
  private static final BigDecimal PESO_ESPECIFICO_CONCRETO = new BigDecimal("25");
  private final CalculadorSecaoVergaConcreto calculadorSecao;

  CalculadoraResistenciaContraverga(CalculadorSecaoVergaConcreto calculadorSecao) {
    this.calculadorSecao = calculadorSecao;
  }

  ResultadoLimiteCarga calcular(BigDecimal vaoLivreM, BigDecimal larguraM, BigDecimal alturaM) {
    ResultadoLimiteCarga flexao =
        calculadorSecao.calcular(vaoLivreM, larguraM, alturaM, BigDecimal.ZERO);
    BigDecimal cargaPropria =
        flexao.cargaSolicitanteKN() == null
            ? null
            : larguraM
                .multiply(alturaM)
                .multiply(PESO_ESPECIFICO_CONCRETO)
                .multiply(vaoLivreM)
                .multiply(new BigDecimal("1.40"));
    String limitacoes =
        "Comparação apenas da flexão vertical pelo peso próprio da contraverga no vão livre, "
            + "em hipótese biapoiada conservadora que desconsidera o apoio contínuo inferior. "
            + "Não calcula a ação do caixilho, a concentração de tensões nos cantos, a fissuração "
            + "do peitoril, o apoio local, a ancoragem ou o comportamento real da peça apoiada continuamente.";
    return new ResultadoLimiteCarga(
        flexao.estado(),
        cargaPropria,
        flexao.limiteResistenteKN(),
        cargaPropria != null
            && flexao.limiteResistenteKN() != null
            && flexao.limiteResistenteKN().compareTo(cargaPropria) >= 0,
        "PERFIL_INTERNO_CONTRAVERGA_C20_2X6.3_CA50_VAO_HIPOTETICO",
        flexao.fonte(),
        flexao.estado().equals("CALCULADO_COMPARAVEL")
            ? limitacoes
            : flexao.limitacoes() + " " + limitacoes);
  }
}
