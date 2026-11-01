package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.ResultadoVedacaoMadeiraPainel;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import java.math.BigDecimal;
import java.util.List;

/** Calcula a extensão de vedação e sua ação transmitida em um painel estrutural. */
final class CalculadorVedacaoPainelEstrutural {
  private final CalculadorVedacaoAlvenariaPainel calculadorAlvenaria =
      new CalculadorVedacaoAlvenariaPainel();
  private final CalculadorVedacaoMadeiraPainel calculadorMadeira =
      new CalculadorVedacaoMadeiraPainel();

  Resultado calcular(
      Parede parede,
      List<Abertura> aberturas,
      Material material,
      EntradaPilar entradaPilar,
      BigDecimal acaoLinearParede,
      List<BigDecimal> limites,
      int indice,
      int quantidadePaineis,
      boolean possuiEstruturaCompleta) {
    BigDecimal inicio = limites.get(indice);
    BigDecimal fim = limites.get(indice + 1);
    BigDecimal inicioVedacao = inicio;
    BigDecimal fimVedacao = fim;
    if (material == Material.TABUA_E_MATA_JUNTA && possuiEstruturaCompleta) {
      BigDecimal dimensaoPilar = DimensaoPilarAdotada.obter(entradaPilar);
      BigDecimal metadePilar = dimensaoPilar.divide(BigDecimal.valueOf(2));
      inicioVedacao = inicio.add(indice == 0 ? dimensaoPilar : metadePilar);
      fimVedacao = fim.subtract(indice == quantidadePaineis - 1 ? dimensaoPilar : metadePilar);
      if (fimVedacao.compareTo(inicioVedacao) <= 0) {
        throw new AnaliseGeometricaInvalidaException(
            "A distribuição não deixa largura positiva para a vedação entre os pilares");
      }
    }
    BigDecimal cargaParedePainel = acaoLinearParede;
    if (material != Material.TABUA_E_MATA_JUNTA && acaoLinearParede != null) {
      cargaParedePainel = calculadorAlvenaria.calcular(parede, aberturas, material, inicio, fim);
    }
    ResultadoVedacaoMadeiraPainel resultadoMadeira = null;
    if (material == Material.TABUA_E_MATA_JUNTA) {
      var resultadoMadeiraPainel =
          calculadorMadeira.calcular(parede, aberturas, inicioVedacao, fimVedacao, inicio, fim);
      cargaParedePainel = resultadoMadeiraPainel.cargaLinearEquivalente();
      resultadoMadeira = resultadoMadeiraPainel.resultado();
    }
    return new Resultado(inicioVedacao, fimVedacao, cargaParedePainel, resultadoMadeira);
  }

  record Resultado(
      BigDecimal inicioVedacao,
      BigDecimal fimVedacao,
      BigDecimal cargaParedePainel,
      ResultadoVedacaoMadeiraPainel resultadoMadeira) {}
}
