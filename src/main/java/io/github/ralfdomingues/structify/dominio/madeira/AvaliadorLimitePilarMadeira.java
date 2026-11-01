package io.github.ralfdomingues.structify.dominio.madeira;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga;
import java.math.BigDecimal;
import java.util.List;

/** Forma a solicitação de cálculo axial quando as ações do pilar estão classificadas. */
final class AvaliadorLimitePilarMadeira {
  private final CalculadoraResistenciaCompressaoMadeira calculadoraResistencia =
      new CalculadoraResistenciaCompressaoMadeira();

  ResultadoLimiteCarga avaliar(
      int indice,
      List<InventarioEstruturaMadeira.Peca> pilares,
      List<CalculadoraVigaMadeira.Resultado> frechais,
      BigDecimal permanente,
      BigDecimal variavel) {
    boolean parcelasClassificadas =
        (indice == 0
                || "CALCULADO_COMPARAVEL"
                    .equals(frechais.get(indice - 1).resistenciaFlexao().estado()))
            && (indice == frechais.size()
                || "CALCULADO_COMPARAVEL"
                    .equals(frechais.get(indice).resistenciaFlexao().estado()));
    if (!parcelasClassificadas) {
      return new ResultadoLimiteCarga(
          "DADOS_INSUFICIENTES",
          null,
          null,
          false,
          "PERFIL_INTERNO_C14_COMPRIMIDO",
          "ABNT NBR 7190-1:2022, 6.3.3.",
          "A natureza permanente/variável de uma carga recebida não está classificada; não é possível formar uma solicitação de cálculo comparável.");
    }
    BigDecimal solicitacao =
        permanente.multiply(new BigDecimal("1.3")).add(variavel.multiply(new BigDecimal("1.4")));
    return calculadoraResistencia.calcular(
        solicitacao,
        pilares.get(indice).larguraSecao(),
        pilares.get(indice).alturaOuProfundidadeSecao());
  }
}
