package io.github.ralfdomingues.structify.dominio.avaliacao;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Converte comparações de solicitação e limite resistente em impedimentos legíveis. */
final class VerificadorLimitesResistentes {
  List<String> verificar(
      ResultadoDistribuicaoEstrutural distribuicao, List<ElementoVao> elementosVao) {
    List<String> impedimentos = new ArrayList<>();
    for (var painel : distribuicao.paineis()) {
      var viga = painel.resultadoViga();
      if (viga == null) continue;
      var resistenciaViga = viga.resistenciaFlexao();
      if (resistenciaViga != null
          && "CALCULADO_COMPARAVEL".equals(resistenciaViga.estado())
          && resistenciaViga.cargaSolicitanteEquivalenteKN() != null
          && resistenciaViga.limiteCargaEquivalenteKN() != null
          && resistenciaViga
                  .cargaSolicitanteEquivalenteKN()
                  .compareTo(resistenciaViga.limiteCargaEquivalenteKN())
              > 0)
        impedimentos.add(
            formatarFalhaResistente(
                "Viga do painel " + painel.indice(),
                resistenciaViga.cargaSolicitanteEquivalenteKN(),
                resistenciaViga.limiteCargaEquivalenteKN()));
      adicionarFalhaLimite(
          impedimentos, "Laje do painel " + painel.indice(), viga.limiteCargaLaje());
    }
    for (var pilar : distribuicao.pilares()) {
      if (pilar.resultadoPilar() != null)
        adicionarFalhaLimite(
            impedimentos, "Pilar " + pilar.indice(), pilar.resultadoPilar().limiteCarga());
    }
    for (ElementoVao elemento : elementosVao) {
      // O vão livre da contraverga é apenas uma envoltória de referência;
      // não classifica a casa apoiada continuamente sob a janela.
      if (elemento.tipoElemento()
              == io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoElementoVao.VERGA
          && elemento.solicitacao() != null)
        adicionarFalhaLimite(
            impedimentos,
            "Verga da abertura " + elemento.indiceAbertura(),
            elemento.solicitacao().limiteCarga());
    }
    return impedimentos;
  }

  private void adicionarFalhaLimite(
      List<String> impedimentos, String elemento, ResultadoLimiteCarga limite) {
    if (limite != null
        && "CALCULADO_COMPARAVEL".equals(limite.estado())
        && limite.cargaSolicitanteKN() != null
        && limite.limiteResistenteKN() != null
        && limite.cargaSolicitanteKN().compareTo(limite.limiteResistenteKN()) > 0)
      impedimentos.add(
          formatarFalhaResistente(
              elemento, limite.cargaSolicitanteKN(), limite.limiteResistenteKN()));
  }

  private String formatarFalhaResistente(
      String elemento, BigDecimal solicitacao, BigDecimal limite) {
    var formato =
        new DecimalFormat("0.00", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-BR")));
    return elemento
        + " não atende: solicitação "
        + formato.format(solicitacao)
        + " kN > limite resistente "
        + formato.format(limite)
        + " kN.";
  }
}
