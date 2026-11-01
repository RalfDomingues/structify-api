package io.github.ralfdomingues.structify.dominio.avaliacao;

import io.github.ralfdomingues.structify.dominio.madeira.CalculadoraResistenciaFlexaoMadeira;
import io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Coleta os elementos da Casa de Araucária que excedem os limites resistentes calculados. */
final class VerificadorResistenciaCasaAraucaria {
  List<String> verificar(ResultadoCasaAraucaria casa) {
    List<String> impedimentos = new ArrayList<>();
    for (int indice = 0; indice < casa.solicitacoes().baldrames().size(); indice++)
      adicionarFalhaFlexao(
          impedimentos,
          "Baldrame",
          indice,
          casa.solicitacoes().baldrames().get(indice).resistenciaFlexao());
    for (int indice = 0; indice < casa.solicitacoes().frechais().size(); indice++)
      adicionarFalhaFlexao(
          impedimentos,
          "Frechal",
          indice,
          casa.solicitacoes().frechais().get(indice).resistenciaFlexao());
    for (int indice = 0; indice < casa.solicitacoes().limitesCargaPilares().size(); indice++) {
      var limite = casa.solicitacoes().limitesCargaPilares().get(indice);
      if ("CALCULADO_COMPARAVEL".equals(limite.estado()) && !limite.capacidadeSuficiente())
        impedimentos.add(
            formatarFalha(
                "Esteio " + (indice + 1),
                limite.cargaSolicitanteKN(),
                limite.limiteResistenteKN()));
    }
    if (casa.pisoSuperior() != null)
      casa.pisoSuperior()
          .barrotes()
          .forEach(
              barrote ->
                  adicionarFalhaFlexao(
                      impedimentos,
                      "Barrote",
                      barrote.indice() - 1,
                      barrote.solicitacao().resistenciaFlexao()));
    return List.copyOf(impedimentos);
  }

  private void adicionarFalhaFlexao(
      List<String> impedimentos,
      String nome,
      int indice,
      CalculadoraResistenciaFlexaoMadeira.Resultado resistencia) {
    if (resistencia != null
        && "CALCULADO_COMPARAVEL".equals(resistencia.estado())
        && !resistencia.secaoAtende())
      impedimentos.add(
          formatarFalha(
              nome + " " + (indice + 1),
              resistencia.cargaSolicitanteEquivalenteKN(),
              resistencia.limiteCargaEquivalenteKN()));
  }

  private String formatarFalha(String elemento, BigDecimal solicitacao, BigDecimal limite) {
    return elemento
        + " não atende: solicitação "
        + formatarKN(solicitacao)
        + " kN > limite resistente "
        + formatarKN(limite)
        + " kN.";
  }

  private String formatarKN(BigDecimal valor) {
    var formato =
        new DecimalFormat("0.00", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-BR")));
    return formato.format(valor);
  }
}
