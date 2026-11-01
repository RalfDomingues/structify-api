package io.github.ralfdomingues.structify.dominio.pilar;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga;
import java.math.BigDecimal;
import java.util.List;

/** Monta o resultado público do pré-dimensionamento do pilar e suas memórias técnicas. */
final class MontadorResultadoPilarConcreto {
  ResultadoPilar montar(
      EntradaPilar entrada,
      BigDecimal menorDimensao,
      BigDecimal gammaCorrecao,
      BigDecimal gammaN,
      BigDecimal solicitacaoViga,
      BuscadorSecaoPilarConcreto.Resultado secao,
      List<ParcelaSolicitacaoPilar> parcelas,
      ResultadoLimiteCarga comparacaoCarga) {
    return new ResultadoPilar(
        "PILAR-GEO-001",
        entrada.alturaLivre(),
        entrada.posicao(),
        menorDimensao,
        secao.maiorDimensao(),
        secao.areaTeorica(),
        secao.areaAdotada(),
        gammaCorrecao,
        gammaN,
        solicitacaoViga,
        secao.pesoProprio(),
        secao.solicitacaoTotal(),
        List.copyOf(parcelas),
        comparacaoCarga,
        "NAO_VERIFICADO",
        "As naturezas explicitamente informadas são preservadas; quando ausentes, a ação é considerada permanente e isso é indicado por parcela. "
            + "Os coeficientes 1,35 e 1,50 permanecem como política legada provisória até validação da referência normativa vigente. "
            + "Nas vigas biapoiadas, R_k = q_k x L / 2. "
            + "N_d = γ_n x [soma das ações de cálculo + 1,35 x peso próprio do pilar]; "
            + "A_c = (N_d / σ_id) x γ_corr; seção arredondada para centímetros inteiros e área mínima de 360 cm².",
        "Melo (2013), p. 33-36 e apêndice A; fontes locais consultadas: ABNT NBR 8681:2003, versão corrigida 2004, 5.1.3 e tabelas 1 e 4; "
            + "ABNT NBR 6118:2023, 13.2.3; ABNT NBR 6120:2019, Tabela 1. A edição vigente da NBR 8681 e seus coeficientes ainda requerem validação.",
        "Pré-dimensionamento de um pilar de um pavimento que recebe reações das vigas biapoiadas conectadas e, quando informadas, "
            + "reações tributárias da laje já calculadas pelo modelo. "
            + "A fórmula de Melo usa tensão ideal histórica para CA-50 e 2% de armadura. Não verifica esbeltez, excentricidades, "
            + "efeitos de segunda ordem, flexo-compressão, armaduras, estabilidade ou detalhamento.");
  }
}
