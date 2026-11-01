package io.github.ralfdomingues.structify.dominio.regratecnica;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RegraCargaLinearParedeTest {
  private final RegraCargaLinearParede regra = new RegraCargaLinearParede();

  @Test
  void deveCalcularBlocoCeramicoDeNoveCentimetrosPelaNbr6120() {
    ResultadoRegraTecnica resultado =
        regra.avaliar(
            new Parede(new BigDecimal("4.00"), new BigDecimal("2.80"), new BigDecimal("0.09")),
            Material.BLOCO_CERAMICO);
    assertThat(resultado.aplicavel()).isTrue();
    assertThat(resultado.nivel()).isEqualTo(NivelResultadoRegra.INFORMACAO);
    assertThat(resultado.valor()).isEqualByComparingTo("1.96");
    assertThat(resultado.unidade()).isEqualTo("kN/m");
    assertThat(resultado.fonte()).contains("NBR 6120:2019", "Tabela 2", "p. 11");
    assertThat(resultado.versao()).isEqualTo("2.4.0");
    assertThat(resultado.interpretacao())
        .contains("ação permanente linear", "não é", "dimensionamento");
    assertThat(resultado.motivoAplicabilidade()).contains("peso por área explícito");
    assertThat(resultado.referenciaAtualRelacionada()).contains("Melo (2013)", "Errata 1:2019");
    assertThat(resultado.estadoVerificacaoEstrutural()).isEqualTo("NÃO VERIFICADO");
    assertThat(resultado.naturezaResultado()).contains("SOLICITAÇÃO", "PESO PRÓPRIO DA VEDAÇÃO");
  }

  @Test
  void deveCalcularCargaDeBlocoDeConcretoComValorDaTabela() {
    ResultadoRegraTecnica resultado =
        regra.avaliar(
            new Parede(new BigDecimal("5.00"), new BigDecimal("3.00"), new BigDecimal("0.09")),
            Material.BLOCO_CONCRETO);
    assertThat(resultado.valor()).isEqualByComparingTo("3.30");
  }

  @Test
  void deveDescontarAberturasDaAcaoMediaDaAlvenaria() {
    Parede parede = new Parede(new BigDecimal("8"), new BigDecimal("2.8"), new BigDecimal("0.09"));
    List<Abertura> aberturas =
        List.of(
            new Abertura(
                TipoAbertura.JANELA,
                new BigDecimal("1.2"),
                new BigDecimal("1.2"),
                1,
                new BigDecimal("1.775"),
                new BigDecimal("0.8")),
            new Abertura(
                TipoAbertura.PORTA,
                new BigDecimal("0.9"),
                new BigDecimal("2.1"),
                1,
                new BigDecimal("4.697"),
                null),
            new Abertura(
                TipoAbertura.JANELA,
                new BigDecimal("1.2"),
                new BigDecimal("1.2"),
                1,
                new BigDecimal("6.3"),
                new BigDecimal("0.8")));
    ResultadoRegraTecnica semAberturas = regra.avaliar(parede, Material.BLOCO_CERAMICO);
    ResultadoRegraTecnica comAberturas = regra.avaliar(parede, Material.BLOCO_CERAMICO, aberturas);
    assertThat(semAberturas.valor()).isEqualByComparingTo("1.96");
    assertThat(comAberturas.valor()).isEqualByComparingTo("1.542625");
    assertThat(comAberturas.valor().multiply(parede.comprimento()))
        .isEqualByComparingTo(
            parede.calcularAreaLiquida(aberturas).multiply(new BigDecimal("0.7")));
    assertThat(comAberturas.memoriaCalculo()).contains("17.63", "desconta as aberturas");
  }

  @Test
  void deveRetornarAcaoLinearPreliminarDaMadeira() {
    Parede parede =
        new Parede(new BigDecimal("8.00"), new BigDecimal("2.80"), new BigDecimal("0.20"));
    List<Abertura> aberturas =
        List.of(
            new Abertura(TipoAbertura.PORTA, new BigDecimal("0.90"), new BigDecimal("2.10"), 1),
            new Abertura(TipoAbertura.JANELA, new BigDecimal("1.20"), new BigDecimal("1.20"), 2));

    ResultadoRegraTecnica resultado = regra.avaliar(parede, Material.TABUA_E_MATA_JUNTA, aberturas);

    assertThat(resultado.codigoRegra()).isEqualTo("CARGA_LINEAR_MADEIRA_001");
    assertThat(resultado.aplicavel()).isTrue();
    assertThat(resultado.valor().setScale(2, RoundingMode.HALF_UP)).isEqualByComparingTo("0.71");
    assertThat(resultado.unidade()).isEqualTo("kN/m");
    assertThat(resultado.memoriaCalculo())
        .contains("V tábuas", "V mata-juntas", "ação linear média")
        .doesNotContain("V esteios", "V quadros", "V enquadramento");
    assertThat(resultado.fonte()).contains("NBR 6120:2019", "Batista (2007)", "IPT");
    assertThat(resultado.limitacoes()).contains("5,3955 kN/m³", "não de resistência");
  }

  @Test
  void deveUsarPosicaoDaJanelaNoPesoDaParedeDeMadeira() {
    Parede parede =
        new Parede(new BigDecimal("2.00"), new BigDecimal("3.00"), new BigDecimal("0.10"));
    Abertura sobreJunta =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("0.20"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("0.60"),
            new BigDecimal("1.00"));
    Abertura entreJuntas =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("0.20"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("0.75"),
            new BigDecimal("1.00"));

    ResultadoRegraTecnica cargaSobreJunta =
        regra.avaliar(parede, Material.TABUA_E_MATA_JUNTA, List.of(sobreJunta));
    ResultadoRegraTecnica cargaEntreJuntas =
        regra.avaliar(parede, Material.TABUA_E_MATA_JUNTA, List.of(entreJuntas));

    assertThat(cargaSobreJunta.memoriaCalculo()).contains("V mata-juntas = 0.024480");
    assertThat(cargaEntreJuntas.memoriaCalculo()).contains("V mata-juntas = 0.025920");
  }

  @Test
  void deveManterCargaLinearProporcionalAAltura() {
    ResultadoRegraTecnica resultadoDoisMetros =
        regra.avaliar(
            new Parede(new BigDecimal("4"), new BigDecimal("2"), new BigDecimal("0.09")),
            Material.BLOCO_CERAMICO);
    ResultadoRegraTecnica resultadoQuatroMetros =
        regra.avaliar(
            new Parede(new BigDecimal("4"), new BigDecimal("4"), new BigDecimal("0.09")),
            Material.BLOCO_CERAMICO);
    assertThat(resultadoQuatroMetros.valor())
        .isEqualByComparingTo(resultadoDoisMetros.valor().multiply(new BigDecimal("2")));
  }

  @Test
  void deveSelecionarReferenciaMaisProximaMesmoQuandoDiferencaSuperaUmCentimetro() {
    ResultadoRegraTecnica resultado =
        regra.avaliar(
            new Parede(new BigDecimal("4.00"), new BigDecimal("2.80"), new BigDecimal("0.16")),
            Material.BLOCO_CERAMICO);
    assertThat(resultado.aplicavel()).isTrue();
    assertThat(resultado.nivel()).isEqualTo(NivelResultadoRegra.INFORMACAO);
    assertThat(resultado.valor()).isEqualByComparingTo("3.08");
    assertThat(resultado.memoriaCalculo()).contains("16 cm", "14 cm", "diferença = 2 cm");
  }

  @Test
  void deveUsarDezenoveCentimetrosComoReferenciaParaParedeDeConcretoDeVinte() {
    ResultadoRegraTecnica resultado =
        regra.avaliar(
            new Parede(new BigDecimal("8.00"), new BigDecimal("2.80"), new BigDecimal("0.20")),
            Material.BLOCO_CONCRETO);

    assertThat(resultado.aplicavel()).isTrue();
    assertThat(resultado.nivel()).isEqualTo(NivelResultadoRegra.INFORMACAO);
    assertThat(resultado.valor()).isEqualByComparingTo("5.04");
    assertThat(resultado.mensagem()).contains("espessura informada", "mais próxima");
    assertThat(resultado.memoriaCalculo()).contains("20 cm", "19 cm", "diferença = 1 cm");
    assertThat(resultado.motivoAplicabilidade())
        .contains("20 cm", "19 cm", "limite correspondente");
  }

  @Test
  void deveFixarDezenoveCentimetrosAcimaDoMaiorValorPublicado() {
    ResultadoRegraTecnica resultado =
        regra.avaliar(
            new Parede(new BigDecimal("8.00"), new BigDecimal("2.80"), new BigDecimal("0.50")),
            Material.BLOCO_CONCRETO);

    assertThat(resultado.aplicavel()).isTrue();
    assertThat(resultado.valor()).isEqualByComparingTo("5.04");
    assertThat(resultado.memoriaCalculo()).contains("50 cm", "19 cm", "diferença = 31 cm");
  }

  @Test
  void deveFixarSeisVirgulaCincoNoConcretoAbaixoDoMenorValorPublicado() {
    ResultadoRegraTecnica resultado =
        regra.avaliar(
            new Parede(new BigDecimal("8.00"), new BigDecimal("2.80"), new BigDecimal("0.04")),
            Material.BLOCO_CONCRETO);

    assertThat(resultado.aplicavel()).isTrue();
    assertThat(resultado.valor()).isEqualByComparingTo("2.80");
    assertThat(resultado.memoriaCalculo()).contains("4 cm", "6,5 cm", "diferença = 2,5 cm");
  }

  @ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource(
      value = {"0.07; 6,5 cm", "0.085; 9 cm", "0.12; 11,5 cm", "0.138; 14 cm", "0.30; 19 cm"},
      delimiter = ';')
  void deveSelecionarReferenciaMaisProximaNoConcreto(String espessura, String referenciaEsperada) {
    ResultadoRegraTecnica resultado =
        regra.avaliar(
            new Parede(new BigDecimal("4"), new BigDecimal("2.8"), new BigDecimal(espessura)),
            Material.BLOCO_CONCRETO);

    assertThat(resultado.aplicavel()).isTrue();
    assertThat(resultado.memoriaCalculo())
        .contains("espessura de referência = " + referenciaEsperada);
  }

  @Test
  void deveUsarQuatorzeCentimetrosComoReferenciaParaParedeCeramicaDeTrezeVirgulaOito() {
    ResultadoRegraTecnica resultado =
        regra.avaliar(
            new Parede(new BigDecimal("8.00"), new BigDecimal("2.80"), new BigDecimal("0.138")),
            Material.BLOCO_CERAMICO);

    assertThat(resultado.aplicavel()).isTrue();
    assertThat(resultado.nivel()).isEqualTo(NivelResultadoRegra.INFORMACAO);
    assertThat(resultado.valor()).isEqualByComparingTo("3.08");
    assertThat(resultado.memoriaCalculo()).contains("13,8 cm", "14 cm", "diferença = 0,2 cm");
  }

  @Test
  void deveAceitarEspessuraEquivalenteComEscalaDiferente() {
    ResultadoRegraTecnica resultado =
        regra.avaliar(
            new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.0900")),
            Material.BLOCO_CERAMICO);
    assertThat(resultado.aplicavel()).isTrue();
  }

  @ParameterizedTest
  @ValueSource(strings = {"0.0899", "0.0901", "0.1399", "0.1401"})
  void deveAproximarValoresImediatamenteForaDasEspessurasPublicadas(String espessura) {
    ResultadoRegraTecnica resultado =
        regra.avaliar(
            new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal(espessura)),
            Material.BLOCO_CERAMICO);
    assertThat(resultado.aplicavel()).isTrue();
    assertThat(resultado.nivel()).isEqualTo(NivelResultadoRegra.INFORMACAO);
  }
}
