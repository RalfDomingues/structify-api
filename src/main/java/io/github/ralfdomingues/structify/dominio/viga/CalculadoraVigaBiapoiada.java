package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * VIGA-GEO-001 e VIGA-CARGA-001. Fontes: Melo (2013), p. 28-38; ABNT NBR 6118:2023, 13.2.2; ABNT
 * NBR 6120:2019, 5.2, 5.3 e Tabela 1. Recorte: viga retangular de concreto armado, tramo biapoiado
 * e carga uniformemente distribuida.
 */
public class CalculadoraVigaBiapoiada {

  private final BuscadorLarguraViga buscadorLargura;
  private final CalculadorAlturaVigaPreliminar calculadorAltura =
      new CalculadorAlturaVigaPreliminar();
  private final CalculadorCargaLajeViga calculadorCargaLaje = new CalculadorCargaLajeViga();
  private final CalculadorMomentosVigaBiapoiada calculadorMomentos =
      new CalculadorMomentosVigaBiapoiada();
  private final CalculadorParcelasCargaViga calculadorParcelas = new CalculadorParcelasCargaViga();
  private final MontadorResultadoVigaBiapoiada montadorResultado =
      new MontadorResultadoVigaBiapoiada();

  public CalculadoraVigaBiapoiada() {
    this.buscadorLargura = new BuscadorLarguraViga(this);
  }

  public ResultadoViga calcular(EntradaViga entrada, BigDecimal acaoLinearParede, BigDecimal vao) {
    if (entrada.largura() != null) return calcularComLargura(entrada, acaoLinearParede, vao);
    return buscadorLargura.calcular(entrada, acaoLinearParede, vao);
  }

  ResultadoViga calcularComLargura(
      EntradaViga entrada, BigDecimal acaoLinearParede, BigDecimal vao) {
    calculadorCargaLaje.validar(entrada);

    var alturas = calculadorAltura.calcular(vao);

    var resultadoCargaLaje = calculadorCargaLaje.calcular(entrada, vao);
    var resultadoParcelas =
        calculadorParcelas.calcular(
            entrada, alturas.adotada(), acaoLinearParede, resultadoCargaLaje);
    List<ParcelaCargaViga> parcelas = resultadoParcelas.parcelas();
    BigDecimal pesoProprio = resultadoParcelas.pesoProprio();
    BigDecimal cargaTotal = resultadoParcelas.cargaTotal();
    BigDecimal momento =
        cargaTotal.multiply(vao.pow(2)).divide(new BigDecimal("8"), 8, RoundingMode.HALF_UP);
    BigDecimal cortante =
        cargaTotal.multiply(vao).divide(new BigDecimal("2"), 8, RoundingMode.HALF_UP);
    var momentos = calculadorMomentos.calcular(parcelas, pesoProprio, vao);
    CalculadoraResistenciaFlexaoConcreto.Resultado resistencia =
        new CalculadoraResistenciaFlexaoConcreto()
            .calcular(
                entrada.largura(),
                alturas.adotada(),
                entrada.fck(),
                momentos.permanenteEstrutural(),
                momentos.permanenteOutros(),
                momentos.variavel(),
                vao);

    return montadorResultado.montar(
        entrada,
        vao,
        alturas.semArredondamento(),
        alturas.adotada(),
        parcelas,
        cargaTotal,
        momento,
        cortante,
        resultadoCargaLaje.aviso(),
        resistencia,
        resultadoCargaLaje.limiteCarga());
  }
}
