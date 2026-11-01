package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;

/** Seleciona a menor largura de seção cuja comparação preliminar de flexão atende. */
final class BuscadorLarguraViga {
  private static final BigDecimal LARGURA_MINIMA_VIGA = new BigDecimal("0.12");
  private static final BigDecimal LARGURA_MAXIMA_BUSCA_AUTOMATICA = new BigDecimal("2.00");
  private final CalculadoraVigaBiapoiada calculadora;
  private final AnotadorBuscaLarguraViga anotador = new AnotadorBuscaLarguraViga();

  BuscadorLarguraViga(CalculadoraVigaBiapoiada calculadora) {
    this.calculadora = calculadora;
  }

  ResultadoViga calcular(EntradaViga entrada, BigDecimal acaoLinearParede, BigDecimal vao) {
    int larguraMinimaCm = LARGURA_MINIMA_VIGA.movePointRight(2).intValueExact();
    int larguraMaximaCm = LARGURA_MAXIMA_BUSCA_AUTOMATICA.movePointRight(2).intValueExact();
    ResultadoViga resultadoMinimo =
        calculadora.calcularComLargura(
            comLargura(entrada, BigDecimal.valueOf(larguraMinimaCm, 2)), acaoLinearParede, vao);
    if (secaoAtende(resultadoMinimo)) return anotador.anotar(resultadoMinimo);

    int larguraInsuficienteCm = larguraMinimaCm;
    int larguraSuficienteCm = -1;
    ResultadoViga maiorSecaoTentada = resultadoMinimo;
    for (int larguraCm = larguraMinimaCm * 2;
        larguraCm <= larguraMaximaCm;
        larguraCm = Math.min(larguraMaximaCm, larguraCm * 2)) {
      maiorSecaoTentada =
          calculadora.calcularComLargura(
              comLargura(entrada, BigDecimal.valueOf(larguraCm, 2)), acaoLinearParede, vao);
      if (secaoAtende(maiorSecaoTentada)) {
        larguraSuficienteCm = larguraCm;
        break;
      }
      larguraInsuficienteCm = larguraCm;
      if (larguraCm == larguraMaximaCm) break;
    }
    if (larguraSuficienteCm < 0) return anotador.anotar(maiorSecaoTentada);

    while (larguraSuficienteCm - larguraInsuficienteCm > 1) {
      int larguraTesteCm = (larguraSuficienteCm + larguraInsuficienteCm) / 2;
      ResultadoViga resultadoTeste =
          calculadora.calcularComLargura(
              comLargura(entrada, BigDecimal.valueOf(larguraTesteCm, 2)), acaoLinearParede, vao);
      if (secaoAtende(resultadoTeste)) larguraSuficienteCm = larguraTesteCm;
      else larguraInsuficienteCm = larguraTesteCm;
    }
    ResultadoViga resultadoFinal =
        calculadora.calcularComLargura(
            comLargura(entrada, BigDecimal.valueOf(larguraSuficienteCm, 2)), acaoLinearParede, vao);
    return anotador.anotar(resultadoFinal);
  }

  private boolean secaoAtende(ResultadoViga resultado) {
    return resultado.resistenciaFlexao() != null && resultado.resistenciaFlexao().secaoAtende();
  }

  private EntradaViga comLargura(EntradaViga entrada, BigDecimal largura) {
    return new EntradaViga(
        largura,
        entrada.fck(),
        entrada.cargaLajePorArea(),
        entrada.areaInfluenciaLaje(),
        entrada.vaoLaje(),
        entrada.espessuraLaje(),
        entrada.tipoUsoLaje(),
        entrada.sobrecargaPersonalizadaLaje(),
        entrada.cargaAdicionalLinear(),
        entrada.naturezaCargaAdicional());
  }
}
