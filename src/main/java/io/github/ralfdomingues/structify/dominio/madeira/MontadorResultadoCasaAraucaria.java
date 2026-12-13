package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.util.List;

/** Monta a resposta da análise da casa e registra as hipóteses e limitações do resultado. */
final class MontadorResultadoCasaAraucaria {
  ResultadoCasaAraucaria montar(
      List<ResultadoCasaAraucaria.Painel> paineis,
      InventarioEstruturaMadeira.Resultado inventario,
      CalculadoraEstruturaMadeira.Resultado solicitacoes,
      CalculadoraPisoMadeira.Resultado resultadoPiso,
      BigDecimal volumeVedacao,
      boolean incluirEsteiosIntermediarios,
      boolean pisoCompartilhado) {
    return new ResultadoCasaAraucaria(
        List.copyOf(paineis),
        inventario,
        solicitacoes,
        resultadoPiso,
        volumeVedacao,
        volumeVedacao
            .add(inventario.volumeTotal())
            .add(resultadoPiso == null ? BigDecimal.ZERO : resultadoPiso.volumeTotal()),
        "Szucs e Batista (2007); Batista (2007), seções 3.5.2–3.5.5; IPT, ficha pinho-do-paraná.",
        "Baldrames 10 × 38 cm; frechais ajustados individualmente em passos de 1 cm. O sistema aumenta a largura até 30 cm e depois a altura disponível até o topo das aberturas; se essa altura se esgotar, continua aumentando a largura até atender à flexão preliminar calculada. Esteios quadrados dimensionados individualmente a partir da carga axial, de 10 a 30 cm, em incrementos de 1 cm. "
            + (incluirEsteiosIntermediarios
                ? "A faixa de vãos de 3 a 7 m e alvo de 4,5 m é somente referência de distribuição, não vão seguro para madeira."
                : "Sem esteios intermediários, o vão completo permanece entre os dois apoios extremos e não representa vão seguro para madeira."),
        "A compressão dos esteios é verificada somente para a seção quadrada interna C14; não avalia instabilidade, excentricidade, flexocompressão, ligações, contraventamento, umidade ou fundações. A flexão das vigas não avalia flecha, estabilidade lateral, cisalhamento ou ligações. "
            + (pisoCompartilhado
                ? "A parede recebe a parcela de carga atribuída aos seus frechais na malha compartilhada, distribuída proporcionalmente ao comprimento dos painéis. "
                    + "A orientação unidirecional dos barrotes e as áreas tributárias são hipóteses geométricas preliminares; reações em esteios físicos compartilhados ainda não são agregadas."
                : resultadoPiso == null
                    ? "Piso superior ausente desta análise."
                    : "O outro apoio dos barrotes superiores não integra os pilares desta parede."));
  }
}
