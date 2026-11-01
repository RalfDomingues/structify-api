package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Monta as solicitações dos baldrames e frechais da estrutura de madeira. */
final class CalculadorVigasGaiolaMadeira {
  private final CalculadoraVigaMadeira calculadoraViga = new CalculadoraVigaMadeira();
  private final MontadorParcelasCargaFrechalMadeira montadorParcelasFrechal =
      new MontadorParcelasCargaFrechalMadeira();
  private final CalculadorPainelVigasMadeira calculadorPainel =
      new CalculadorPainelVigasMadeira(calculadoraViga, montadorParcelasFrechal);

  Resultado calcular(
      InventarioEstruturaMadeira.Resultado inventario,
      List<BigDecimal> pesosVedacaoPorPainel,
      List<BigDecimal> reacoesPisoNoFrechal,
      List<BigDecimal> reacoesVariaveisPiso,
      boolean naturezaSeparada) {
    if (inventario == null || pesosVedacaoPorPainel == null) {
      throw new IllegalArgumentException("Inventario e pesos da vedacao sao obrigatorios");
    }
    var baldrames = inventario.pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.BALDRAME);
    var frechais = inventario.pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.FRECHAL);
    var pilares = inventario.pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.PILAR);
    if ((!naturezaSeparada
            && (reacoesPisoNoFrechal == null || reacoesPisoNoFrechal.size() != baldrames.size()))
        || (naturezaSeparada
            && (reacoesPisoNoFrechal == null
                || reacoesVariaveisPiso == null
                || reacoesPisoNoFrechal.size() != baldrames.size()
                || reacoesVariaveisPiso.size() != baldrames.size()))
        || pesosVedacaoPorPainel.size() != baldrames.size()
        || frechais.size() != baldrames.size()
        || pilares.size() != baldrames.size() + 1) {
      throw new IllegalArgumentException(
          "Cada painel exige baldrame, frechal e pilares nos seus eixos");
    }
    List<CalculadoraVigaMadeira.Resultado> resultadosBaldrame = new ArrayList<>();
    List<CalculadoraVigaMadeira.Resultado> resultadosFrechal = new ArrayList<>();
    for (int indice = 0; indice < baldrames.size(); indice++) {
      var resultadoPainel =
          calculadorPainel.calcular(
              baldrames.get(indice),
              frechais.get(indice),
              pilares.get(indice),
              pilares.get(indice + 1),
              pesosVedacaoPorPainel.get(indice),
              reacoesPisoNoFrechal.get(indice),
              naturezaSeparada ? reacoesVariaveisPiso.get(indice) : BigDecimal.ZERO,
              naturezaSeparada);
      resultadosBaldrame.add(resultadoPainel.baldrame());
      resultadosFrechal.add(resultadoPainel.frechal());
    }
    return new Resultado(List.copyOf(resultadosBaldrame), List.copyOf(resultadosFrechal));
  }

  record Resultado(
      List<CalculadoraVigaMadeira.Resultado> baldrames,
      List<CalculadoraVigaMadeira.Resultado> frechais) {}
}
