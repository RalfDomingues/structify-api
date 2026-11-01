package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.ComposicaoMadeiraTradicional;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.InventarioVedacaoMadeira;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.ResultadoVedacaoMadeiraPainel;
import io.github.ralfdomingues.structify.dominio.regratecnica.CalculadoraAcaoLinearMadeira;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Calcula inventário e ação da vedação de tábuas dentro de um painel. */
final class CalculadorVedacaoMadeiraPainel {
  private final CalculadoraAcaoLinearMadeira calculadoraAcao = new CalculadoraAcaoLinearMadeira();

  Resultado calcular(
      Parede parede,
      List<Abertura> aberturas,
      BigDecimal inicioVedacao,
      BigDecimal fimVedacao,
      BigDecimal inicioPainel,
      BigDecimal fimPainel) {
    var inventario =
        InventarioVedacaoMadeira.calcularTrecho(
            parede,
            aberturas,
            ComposicaoMadeiraTradicional.parametros(parede),
            inicioVedacao,
            fimVedacao);
    var acao = calculadoraAcao.calcularTrecho(parede, aberturas, inicioVedacao, fimVedacao);
    BigDecimal cargaLinear =
        acao.pesoTotal().divide(fimPainel.subtract(inicioPainel), 8, RoundingMode.HALF_UP);
    var resultado =
        new ResultadoVedacaoMadeiraPainel(
            inventario.areaTabuas(),
            inventario.metrosMataJuntas(),
            inventario.quantidadeTabuas(parede.altura(), new BigDecimal("0.30")),
            inventario.quantidadeMataJuntas(),
            inventario.volumeTabuas(),
            inventario.volumeMataJuntas(),
            inventario.volumeTotal(),
            acao.pesoTotal(),
            cargaLinear,
            "Área de tábuas e trechos de mata-junta recortados de "
                + inicioVedacao
                + " a "
                + fimVedacao
                + " m; peso = volume instalado × 5,3955 kN/m³; q equivalente = peso / vão nominal da viga, "
                + "para conservar a carga total transmitida.",
            "Szucs e Batista (2007); Batista (2007); IPT, ficha pinho-do-paraná.",
            "Limite axial teórico condicional separado; mata-junta proporcional à parede, com referência provisória de 1,2 cm para 10 cm. "
                + "Pilares e vigas de concreto, se informados, têm cálculos separados.");
    return new Resultado(cargaLinear, resultado);
  }

  record Resultado(BigDecimal cargaLinearEquivalente, ResultadoVedacaoMadeiraPainel resultado) {}
}
