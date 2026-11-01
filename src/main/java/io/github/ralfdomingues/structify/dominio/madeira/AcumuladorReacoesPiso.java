package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Agrega as reações dos barrotes por apoio e por painel da parede. */
final class AcumuladorReacoesPiso {
  private final List<BigDecimal> reacoesPaineis;
  private final List<BigDecimal> reacoesPermanentesPaineis;
  private final List<BigDecimal> reacoesVariaveisPaineis;
  private final List<BigDecimal> reacoesPorApoio;
  private final List<BigDecimal> reacoesPermanentesPorApoio;
  private final List<BigDecimal> reacoesVariaveisPorApoio;

  AcumuladorReacoesPiso(int quantidadeApoios, int quantidadePaineis) {
    reacoesPorApoio = zeros(quantidadeApoios);
    reacoesPermanentesPorApoio = zeros(quantidadeApoios);
    reacoesVariaveisPorApoio = zeros(quantidadeApoios);
    reacoesPaineis = zeros(quantidadePaineis);
    reacoesPermanentesPaineis = zeros(quantidadePaineis);
    reacoesVariaveisPaineis = zeros(quantidadePaineis);
  }

  void registrarTrechos(List<CalculadoraPisoMadeira.Trecho> trechos) {
    for (int indice = 0; indice < trechos.size(); indice++) {
      var solicitacao = trechos.get(indice).solicitacao();
      somar(reacoesPorApoio, indice, solicitacao.reacaoApoioA());
      somar(reacoesPorApoio, indice + 1, solicitacao.reacaoApoioB());
      somar(reacoesPermanentesPorApoio, indice, solicitacao.reacaoPermanenteCaracteristica());
      somar(reacoesPermanentesPorApoio, indice + 1, solicitacao.reacaoPermanenteCaracteristica());
      somar(reacoesVariaveisPorApoio, indice, solicitacao.reacaoVariavelCaracteristica());
      somar(reacoesVariaveisPorApoio, indice + 1, solicitacao.reacaoVariavelCaracteristica());
    }
  }

  void registrarNoPainel(int indicePainel, CalculadoraVigaMadeira.Resultado solicitacao) {
    somar(reacoesPaineis, indicePainel, solicitacao.reacaoApoioA());
    somar(reacoesPermanentesPaineis, indicePainel, solicitacao.reacaoPermanenteCaracteristica());
    somar(reacoesVariaveisPaineis, indicePainel, solicitacao.reacaoVariavelCaracteristica());
  }

  List<BigDecimal> reacoesPaineis() {
    return List.copyOf(reacoesPaineis);
  }

  List<BigDecimal> reacoesPermanentesPaineis() {
    return List.copyOf(reacoesPermanentesPaineis);
  }

  List<BigDecimal> reacoesVariaveisPaineis() {
    return List.copyOf(reacoesVariaveisPaineis);
  }

  List<BigDecimal> reacoesPorApoio() {
    return List.copyOf(reacoesPorApoio);
  }

  List<BigDecimal> reacoesPermanentesPorApoio() {
    return List.copyOf(reacoesPermanentesPorApoio);
  }

  List<BigDecimal> reacoesVariaveisPorApoio() {
    return List.copyOf(reacoesVariaveisPorApoio);
  }

  private static List<BigDecimal> zeros(int quantidade) {
    List<BigDecimal> valores = new ArrayList<>();
    for (int indice = 0; indice < quantidade; indice++) valores.add(BigDecimal.ZERO);
    return valores;
  }

  private static void somar(List<BigDecimal> valores, int indice, BigDecimal parcela) {
    valores.set(indice, valores.get(indice).add(parcela));
  }
}
