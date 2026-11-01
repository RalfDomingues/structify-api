package io.github.ralfdomingues.structify.dominio.madeira;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.ComposicaoMadeiraTradicional;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.GeometriaMadeira;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.InventarioVedacaoMadeira;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.ResultadoVedacaoMadeiraPainel;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Calcula a vedação, o peso e o resultado detalhado de um painel da Casa de Araucária. */
final class CalculadorPainelCasaAraucaria {
  private static final BigDecimal PESO_ESPECIFICO = new BigDecimal("5.3955");

  Resultado calcular(
      Parede parede,
      List<Abertura> aberturas,
      BigDecimal larguraPilarInicio,
      BigDecimal larguraPilarFim,
      List<GeometriaMadeira.Vao> vaos,
      BigDecimal inicio,
      BigDecimal fim,
      int indice,
      int quantidade) {
    BigDecimal inicioVedacao =
        inicio.add(
            indice == 0
                ? larguraPilarInicio
                : larguraPilarInicio.divide(BigDecimal.valueOf(2), 12, RoundingMode.HALF_UP));
    BigDecimal fimVedacao =
        fim.subtract(
            indice == quantidade - 1
                ? larguraPilarFim
                : larguraPilarFim.divide(BigDecimal.valueOf(2), 12, RoundingMode.HALF_UP));
    if (inicioVedacao.compareTo(fimVedacao) >= 0) {
      throw new AnaliseGeometricaInvalidaException(
          "A largura dos pilares não deixa espaço para a vedação; reduza a seção ou revise o comprimento");
    }
    for (var abertura : vaos) {
      if (abertura.inicio().compareTo(fim) < 0
          && abertura.fim().compareTo(inicio) > 0
          && (abertura.inicio().compareTo(inicioVedacao) < 0
              || abertura.fim().compareTo(fimVedacao) > 0)) {
        throw new AnaliseGeometricaInvalidaException(
            "Uma abertura atravessa pilar ou junta do painel de madeira; reposicione o vão");
      }
    }
    var vedacao =
        InventarioVedacaoMadeira.calcularTrecho(
            parede,
            aberturas,
            ComposicaoMadeiraTradicional.parametros(parede),
            inicioVedacao,
            fimVedacao);
    BigDecimal peso = vedacao.volumeTotal().multiply(PESO_ESPECIFICO);
    BigDecimal cargaLinear = peso.divide(fim.subtract(inicio), 12, RoundingMode.HALF_UP);
    var resultadoVedacao =
        new ResultadoVedacaoMadeiraPainel(
            vedacao.areaTabuas(),
            vedacao.metrosMataJuntas(),
            vedacao.quantidadeTabuas(parede.altura(), new BigDecimal("0.30")),
            vedacao.quantidadeMataJuntas(),
            vedacao.volumeTabuas(),
            vedacao.volumeMataJuntas(),
            vedacao.volumeTotal(),
            peso,
            cargaLinear,
            "Trecho entre as faces dos esteios: "
                + inicioVedacao
                + " a "
                + fimVedacao
                + " m; peso = volume instalado × 5,3955 kN/m³; q = peso / vão nominal do baldrame.",
            "Szucs e Batista (2007); Batista (2007); IPT, ficha pinho-do-paraná.",
            "Espessura da mata-junta proporcional à parede, com referência provisória de 1,2 cm para parede de 10 cm; ligações e estabilidade não verificadas.");
    var painel =
        new ResultadoCasaAraucaria.Painel(
            indice + 1, inicio, fim, inicioVedacao, fimVedacao, resultadoVedacao);
    return new Resultado(painel, peso, vedacao.volumeTotal());
  }

  record Resultado(ResultadoCasaAraucaria.Painel painel, BigDecimal peso, BigDecimal volume) {}
}
