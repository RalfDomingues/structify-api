package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import java.math.BigDecimal;
import java.util.List;

/** Define os limites longitudinais dos painéis e valida os apoios explícitos. */
final class CalculadorLimitesPaineisEstruturais {
  private final ValidadorApoiosIntermediarios validadorApoios = new ValidadorApoiosIntermediarios();
  private final SeletorQuantidadePaineisEstruturais seletorQuantidade =
      new SeletorQuantidadePaineisEstruturais();
  private final MontadorLimitesPaineisEstruturais montadorLimites =
      new MontadorLimitesPaineisEstruturais();

  Resultado calcular(
      BigDecimal comprimento,
      List<Abertura> aberturas,
      EntradaPilar entradaPilar,
      boolean possuiEstruturaCompleta,
      List<BigDecimal> apoiosInformados) {
    List<BigDecimal> apoios = apoiosInformados == null ? List.of() : apoiosInformados;
    if (!apoios.isEmpty() && !possuiEstruturaCompleta) {
      throw new AnaliseGeometricaInvalidaException(
          "Apoios intermediários exigem viga e pilar configurados");
    }
    if (!apoios.isEmpty())
      validadorApoios.validar(
          apoios, comprimento, DimensaoPilarAdotada.obter(entradaPilar), aberturas);
    int quantidade = seletorQuantidade.selecionar(comprimento, apoios, possuiEstruturaCompleta);
    return montadorLimites.montar(comprimento, quantidade, apoios);
  }

  record Resultado(int quantidadePaineis, List<BigDecimal> limites, List<BigDecimal> apoios) {}
}
