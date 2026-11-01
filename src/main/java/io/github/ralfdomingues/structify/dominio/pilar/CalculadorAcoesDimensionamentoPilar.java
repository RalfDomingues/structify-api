package io.github.ralfdomingues.structify.dominio.pilar;

import java.math.BigDecimal;
import java.util.List;

/** Aplica os coeficientes de cálculo às ações características que chegam ao pilar. */
final class CalculadorAcoesDimensionamentoPilar {
  private static final BigDecimal GAMMA_CONCRETO_MOLDADO_LOCAL = new BigDecimal("1.35");
  private static final BigDecimal GAMMA_ACAO_GERAL = new BigDecimal("1.50");

  Resultado calcular(List<AcaoCaracteristicaPilar> acoes) {
    var parcelas =
        acoes.stream()
            .map(
                acao -> {
                  // As naturezas explícitas prevalecem sobre o código. Natureza ausente ou
                  // não informada é assumida permanente; mantém-se a política legada de γ.
                  boolean naturezaAssumida =
                      acao.natureza() == null
                          || acao.natureza().isBlank()
                          || "NAO_INFORMADA".equals(acao.natureza());
                  String naturezaConsiderada = naturezaAssumida ? "PERMANENTE" : acao.natureza();
                  boolean permanente = "PERMANENTE".equals(naturezaConsiderada);
                  BigDecimal gamma =
                      permanente && acao.codigo().startsWith("PESO_PROPRIO_VIGA")
                          ? GAMMA_CONCRETO_MOLDADO_LOCAL
                          : GAMMA_ACAO_GERAL;
                  BigDecimal valorCalculo = acao.valorCaracteristico().multiply(gamma);
                  return new ParcelaSolicitacaoPilar(
                      acao.codigo(),
                      acao.descricao(),
                      acao.valorCaracteristico(),
                      gamma,
                      valorCalculo,
                      "kN",
                      naturezaConsiderada,
                      naturezaAssumida);
                })
            .toList();
    BigDecimal solicitacao =
        parcelas.stream()
            .map(ParcelaSolicitacaoPilar::valorDeCalculo)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    return new Resultado(solicitacao, parcelas);
  }

  record Resultado(BigDecimal solicitacao, List<ParcelaSolicitacaoPilar> parcelas) {}
}
