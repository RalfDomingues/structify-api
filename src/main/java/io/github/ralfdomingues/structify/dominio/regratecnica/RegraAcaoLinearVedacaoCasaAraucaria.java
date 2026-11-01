package io.github.ralfdomingues.structify.dominio.regratecnica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Monta a regra linear usando os pesos dos painéis efetivamente calculados. */
public final class RegraAcaoLinearVedacaoCasaAraucaria {
  public ResultadoRegraTecnica avaliar(
      Parede parede, ResultadoRegraTecnica regraBase, ResultadoCasaAraucaria casa) {
    BigDecimal pesoVedacao =
        casa.paineis().stream()
            .map(painel -> painel.vedacao().pesoProprio())
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal acaoLinear = pesoVedacao.divide(parede.comprimento(), 8, RoundingMode.HALF_UP);
    return new ResultadoRegraTecnica(
        regraBase.codigoRegra(),
        regraBase.nome(),
        regraBase.nivel(),
        true,
        "Peso próprio somente da vedação instalada entre as faces dos pilares de madeira.",
        acaoLinear,
        "kN/m",
        "Soma dos pesos dos painéis / comprimento total = "
            + pesoVedacao
            + " kN / "
            + parede.comprimento()
            + " m.",
        regraBase.fonte(),
        regraBase.limitacoes(),
        regraBase.versao(),
        regraBase.interpretacao(),
        regraBase.motivoAplicabilidade(),
        regraBase.referenciaAtualRelacionada(),
        regraBase.confiabilidadeRegra(),
        regraBase.estadoVerificacaoEstrutural(),
        regraBase.grandeza(),
        regraBase.elementoAnalisado(),
        regraBase.trechoAtuacao(),
        regraBase.naturezaResultado());
  }
}
