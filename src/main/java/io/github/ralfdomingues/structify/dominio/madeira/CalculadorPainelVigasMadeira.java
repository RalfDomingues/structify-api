package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Calcula solicitações do baldrame e do frechal para um painel da gaiola. */
final class CalculadorPainelVigasMadeira {
  private final CalculadoraVigaMadeira calculadoraViga;
  private final MontadorParcelasCargaFrechalMadeira montadorParcelasFrechal;

  CalculadorPainelVigasMadeira(
      CalculadoraVigaMadeira calculadoraViga,
      MontadorParcelasCargaFrechalMadeira montadorParcelasFrechal) {
    this.calculadoraViga = calculadoraViga;
    this.montadorParcelasFrechal = montadorParcelasFrechal;
  }

  Resultado calcular(
      InventarioEstruturaMadeira.Peca baldrame,
      InventarioEstruturaMadeira.Peca frechal,
      InventarioEstruturaMadeira.Peca pilarA,
      InventarioEstruturaMadeira.Peca pilarB,
      BigDecimal pesoVedacao,
      BigDecimal reacaoPiso,
      BigDecimal reacaoVariavel,
      boolean naturezaSeparada) {
    if (pesoVedacao == null || pesoVedacao.signum() < 0) {
      throw new IllegalArgumentException("Peso da vedacao deve ser nao negativo");
    }
    if (reacaoPiso == null
        || reacaoPiso.signum() < 0
        || reacaoVariavel == null
        || reacaoVariavel.signum() < 0) {
      throw new IllegalArgumentException("Reacao do piso deve ser nao negativa");
    }
    if (baldrame.inicioHorizontal().compareTo(frechal.inicioHorizontal()) != 0
        || baldrame.fimHorizontal().compareTo(frechal.fimHorizontal()) != 0) {
      throw new IllegalArgumentException(
          "Baldrame e frechal devem compartilhar os eixos do painel");
    }
    BigDecimal pesoEspecifico =
        baldrame.pesoProprio().divide(baldrame.volume(), 12, RoundingMode.HALF_UP);
    BigDecimal qVedacao = pesoVedacao.divide(baldrame.comprimento(), 12, RoundingMode.HALF_UP);
    BigDecimal vaoBaldrame =
        vaoTeorico(
            baldrame.comprimento(),
            pilarA.larguraSecao(),
            pilarB.larguraSecao(),
            baldrame.alturaOuProfundidadeSecao());
    BigDecimal vaoFrechal =
        vaoTeorico(
            frechal.comprimento(),
            pilarA.larguraSecao(),
            pilarB.larguraSecao(),
            frechal.alturaOuProfundidadeSecao());
    var resultadoBaldrame =
        calculadoraViga.calcular(
            new CalculadoraVigaMadeira.Entrada(
                vaoBaldrame,
                baldrame.larguraSecao(),
                baldrame.alturaOuProfundidadeSecao(),
                pesoEspecifico,
                List.of(
                    new CalculadoraVigaMadeira.ParcelaCarga(
                        "VEDACAO",
                        "Peso da vedacao do painel",
                        qVedacao,
                        "PERMANENTE",
                        "q = peso do painel / vao nominal do baldrame")),
                baldrame.comprimento()));
    var parcelasFrechal =
        montadorParcelasFrechal.montar(
            frechal.comprimento(), reacaoPiso, reacaoVariavel, naturezaSeparada);
    var resultadoFrechal =
        calculadoraViga.calcular(
            new CalculadoraVigaMadeira.Entrada(
                vaoFrechal,
                frechal.larguraSecao(),
                frechal.alturaOuProfundidadeSecao(),
                pesoEspecifico,
                List.copyOf(parcelasFrechal),
                frechal.comprimento()));
    return new Resultado(resultadoBaldrame, resultadoFrechal);
  }

  private BigDecimal vaoTeorico(
      BigDecimal distanciaEixos, BigDecimal larguraA, BigDecimal larguraB, BigDecimal altura) {
    BigDecimal vaoLivre =
        distanciaEixos.subtract(
            larguraA.add(larguraB).divide(BigDecimal.valueOf(2), 12, RoundingMode.HALF_UP));
    BigDecimal acrescimo = altura.min(new BigDecimal("0.10"));
    return distanciaEixos.min(vaoLivre.add(acrescimo));
  }

  record Resultado(
      CalculadoraVigaMadeira.Resultado baldrame, CalculadoraVigaMadeira.Resultado frechal) {}
}
