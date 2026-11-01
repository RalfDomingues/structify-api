package io.github.ralfdomingues.structify.dominio.madeira;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga;
import java.math.BigDecimal;
import java.util.List;

/**
 * Caminho preliminar vedacao -> baldrame/frechal -> esteios, com comparação resistente por seção.
 */
public final class CalculadoraEstruturaMadeira {
  private final CalculadorVigasGaiolaMadeira calculadorVigas = new CalculadorVigasGaiolaMadeira();
  private final CalculadorCargasPilaresMadeira calculadorCargasPilares =
      new CalculadorCargasPilaresMadeira();

  public Resultado calcular(
      InventarioEstruturaMadeira.Resultado inventario, List<BigDecimal> pesosVedacaoPorPainel) {
    return calcular(
        inventario,
        pesosVedacaoPorPainel,
        pesosVedacaoPorPainel == null
            ? null
            : pesosVedacaoPorPainel.stream().map(ignorado -> BigDecimal.ZERO).toList());
  }

  public Resultado calcular(
      InventarioEstruturaMadeira.Resultado inventario,
      List<BigDecimal> pesosVedacaoPorPainel,
      List<BigDecimal> reacoesPisoNoFrechal) {
    return calcular(inventario, pesosVedacaoPorPainel, reacoesPisoNoFrechal, null, false);
  }

  public Resultado calcular(
      InventarioEstruturaMadeira.Resultado inventario,
      List<BigDecimal> pesosVedacaoPorPainel,
      List<BigDecimal> reacoesPermanentesPiso,
      List<BigDecimal> reacoesVariaveisPiso) {
    return calcular(
        inventario, pesosVedacaoPorPainel, reacoesPermanentesPiso, reacoesVariaveisPiso, true);
  }

  private Resultado calcular(
      InventarioEstruturaMadeira.Resultado inventario,
      List<BigDecimal> pesosVedacaoPorPainel,
      List<BigDecimal> reacoesPisoNoFrechal,
      List<BigDecimal> reacoesVariaveisPiso,
      boolean naturezaSeparada) {
    var vigas =
        calculadorVigas.calcular(
            inventario,
            pesosVedacaoPorPainel,
            reacoesPisoNoFrechal,
            reacoesVariaveisPiso,
            naturezaSeparada);
    var pilares = inventario.pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.PILAR);
    var resultadoPilares =
        calculadorCargasPilares.calcular(pilares, vigas.baldrames(), vigas.frechais());
    return new Resultado(
        vigas.baldrames(),
        vigas.frechais(),
        resultadoPilares.cargas(),
        resultadoPilares.limites(),
        "NAO_VERIFICADO",
        "Vedacao apoiada somente nos baldrames; frechais recebem seu peso proprio e, se houver, reações dos barrotes. "
            + "Reacoes das duas vigas e peso proprio de cada pilar sao somados no respectivo apoio.",
        "Sem ligacoes ou verificacao resistente. Cargas pontuais dos barrotes sao equivalidas a carga uniforme por painel para obter esforços preliminares; reacoes usam arredondamento a 10 casas decimais.");
  }

  public record Resultado(
      List<CalculadoraVigaMadeira.Resultado> baldrames,
      List<CalculadoraVigaMadeira.Resultado> frechais,
      List<BigDecimal> cargasAxiaisPilares,
      List<ResultadoLimiteCarga> limitesCargaPilares,
      String estadoVerificacaoEstrutural,
      String memoriaCalculo,
      String limitacoes) {}
}
