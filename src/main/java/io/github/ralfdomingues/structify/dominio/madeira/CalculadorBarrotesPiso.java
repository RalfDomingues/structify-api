package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Distribui barrotes pelas faixas tributárias e calcula seus trechos e reações. */
final class CalculadorBarrotesPiso {
  private final DistribuidorFaixasBarrotes distribuidorFaixas = new DistribuidorFaixasBarrotes();
  private final CalculadorTrechosBarrotePiso calculadorTrechos = new CalculadorTrechosBarrotePiso();
  private final LocalizadorPainelBarrote localizadorPainel = new LocalizadorPainelBarrote();
  private static final BigDecimal INCREMENTO_ALTURA = new BigDecimal("0.01");
  private static final BigDecimal ALTURA_MAXIMA = new BigDecimal("0.40");

  Resultado calcular(
      BigDecimal comprimento,
      BigDecimal profundidade,
      BigDecimal sobrecarga,
      BigDecimal cargaPermanentePorArea,
      List<BigDecimal> apoios,
      List<BigDecimal> eixosPaineis,
      BigDecimal pesoEspecifico,
      BigDecimal espacamentoMaximo,
      BigDecimal larguraBarrote,
      BigDecimal alturaBarrote,
      CalculadoraVigaMadeira calculadoraBarrote) {
    List<BigDecimal> eixosApoio = new ArrayList<>();
    eixosApoio.add(BigDecimal.ZERO);
    eixosApoio.addAll(apoios);
    eixosApoio.add(profundidade);
    List<DistribuidorFaixasBarrotes.Faixa> faixas =
        distribuidorFaixas.distribuir(comprimento, espacamentoMaximo);
    List<CalculadoraPisoMadeira.Barrote> barrotes = new ArrayList<>();
    var acumuladorReacoes = new AcumuladorReacoesPiso(eixosApoio.size(), eixosPaineis.size() - 1);
    for (int indice = 0; indice < faixas.size(); indice++) {
      var faixa = faixas.get(indice);
      BigDecimal larguraTributaria = faixa.largura();
      BigDecimal posicao = faixa.posicao();
      BigDecimal alturaCalculada = alturaBarrote;
      List<CalculadoraPisoMadeira.Trecho> trechos;
      while (true) {
        trechos =
            calculadorTrechos.calcular(
                eixosApoio,
                larguraTributaria,
                sobrecarga,
                cargaPermanentePorArea,
                pesoEspecifico,
                larguraBarrote,
                alturaCalculada,
                calculadoraBarrote);
        boolean precisaAumentar =
            trechos.stream()
                .anyMatch(
                    trecho -> {
                      var resistencia = trecho.solicitacao().resistenciaFlexao();
                      return resistencia != null
                          && "CALCULADO_COMPARAVEL".equals(resistencia.estado())
                          && !resistencia.secaoAtende();
                    });
        if (!precisaAumentar || alturaCalculada.compareTo(ALTURA_MAXIMA) >= 0) break;
        alturaCalculada =
            alturaCalculada
                .add(INCREMENTO_ALTURA)
                .setScale(2, RoundingMode.CEILING)
                .min(ALTURA_MAXIMA);
      }
      acumuladorReacoes.registrarTrechos(trechos);
      var calculo = trechos.get(0).solicitacao();
      int painel = localizadorPainel.localizar(posicao, eixosPaineis);
      acumuladorReacoes.registrarNoPainel(painel, calculo);
      BigDecimal reacaoApoioExterno = trechos.getLast().solicitacao().reacaoApoioB();
      barrotes.add(
          new CalculadoraPisoMadeira.Barrote(
              indice + 1,
              posicao,
              larguraTributaria,
              painel + 1,
              profundidade.multiply(larguraBarrote).multiply(alturaCalculada),
              calculo,
              reacaoApoioExterno,
              List.copyOf(trechos)));
    }
    return new Resultado(List.copyOf(eixosApoio), List.copyOf(barrotes), acumuladorReacoes);
  }

  record Resultado(
      List<BigDecimal> eixosApoio,
      List<CalculadoraPisoMadeira.Barrote> barrotes,
      AcumuladorReacoesPiso acumuladorReacoes) {}
}
