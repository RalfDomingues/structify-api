package io.github.ralfdomingues.structify.service.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Offset.offset;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.dominio.avaliacao.EstadoAvaliacao;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class RevisaoSistematicaCenariosTest {

  private final AnaliseGeometricaService service = new AnaliseGeometricaService();

  @ParameterizedTest(name = "parede {0} m -> {1} paineis")
  @CsvSource({
    "3.00, 1",
    "7.00, 1",
    "7.01, 2",
    "8.00, 2",
    "12.00, 3",
    "20.00, 4",
    "70.00, 16",
    "80.00, 18"
  })
  void devePreservarInvariantesEstruturaisEmTodaFaixaDeComprimentos(
      String comprimento, int quantidadePaineis) {
    ResultadoAnaliseGeometrica resultado =
        estruturaCompleta(comprimento, "BLOCO_CERAMICO", List.of());

    var distribuicao = resultado.distribuicaoEstrutural();
    assertThat(distribuicao.quantidadePaineis()).isEqualTo(quantidadePaineis);
    assertThat(distribuicao.quantidadePilares()).isEqualTo(quantidadePaineis + 1);
    assertThat(distribuicao.paineis())
        .hasSize(quantidadePaineis)
        .allSatisfy(
            painel -> {
              assertThat(painel.fim().subtract(painel.inicio()))
                  .isEqualByComparingTo(painel.comprimento());
              assertThat(painel.resultadoViga().reacaoApoioA())
                  .isEqualByComparingTo(painel.resultadoViga().reacaoApoioB());
              assertThat(painel.resultadoViga().momentoFletorCaracteristicoMaximo()).isPositive();
            });
    BigDecimal somaComprimentos =
        distribuicao.paineis().stream()
            .map(painel -> painel.comprimento())
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    assertThat(somaComprimentos).isCloseTo(bd(comprimento), offset(bd("0.000001")));
    assertThat(distribuicao.pilares().getFirst().inicioHorizontal())
        .isEqualByComparingTo(BigDecimal.ZERO);
    assertThat(distribuicao.pilares().getLast().fimHorizontal()).isEqualByComparingTo(comprimento);
    assertThat(distribuicao.pilares())
        .allSatisfy(
            pilar -> {
              assertThat(pilar.inicioHorizontal()).isGreaterThanOrEqualTo(BigDecimal.ZERO);
              assertThat(pilar.fimHorizontal()).isLessThanOrEqualTo(bd(comprimento));
              assertThat(pilar.fimHorizontal().subtract(pilar.inicioHorizontal()))
                  .isEqualByComparingTo(pilar.dimensaoLongitudinal());
            });
  }

  @ParameterizedTest(name = "{0} com {1}")
  @MethodSource("materiaisEAberturas")
  void deveCombinarMateriaisComGeometriasDeAberturaSemPerderIdentidades(
      String material, String descricao, List<Abertura> aberturas, int elementosLocaisEsperados) {
    BigDecimal espessura = material.equals("TABUA_E_MATA_JUNTA") ? bd("0.10") : bd("0.09");
    ResultadoAnaliseGeometrica resultado =
        service.analisar(bd("12.00"), bd("3.00"), espessura, material, aberturas);

    assertThat(resultado.areaBruta())
        .as(descricao)
        .isEqualByComparingTo(resultado.areaLiquida().add(resultado.areaAberturas()));
    assertThat(resultado.areaAberturas())
        .isEqualByComparingTo(resultado.areaPortas().add(resultado.areaJanelas()));
    assertThat(resultado.volume())
        .isEqualByComparingTo(resultado.areaLiquida().multiply(espessura));
    assertThat(resultado.estimativaMaterial().quantidade()).isPositive();
    assertThat(resultado.elementosVao()).hasSize(elementosLocaisEsperados);
  }

  @ParameterizedTest(name = "vao {0} m")
  @CsvSource({"1.20, true, 2", "1.21, true, 2", "1.50, true, 2", "1.51, false, 2"})
  void deveProtegerLimitesDeAplicabilidadeDosElementosLocais(
      String largura, boolean aplicavel, int quantidadeElementos) {
    Abertura janela = janela(largura, "1.00", "3.00", "0.90");
    ResultadoAnaliseGeometrica resultado =
        service.analisar(bd("8.00"), bd("3.00"), bd("0.09"), "BLOCO_CERAMICO", List.of(janela));

    assertThat(resultado.elementosVao())
        .hasSize(quantidadeElementos)
        .allMatch(elemento -> elemento.aplicavel() == aplicavel);
    if (new BigDecimal(largura).compareTo(bd("1.20")) > 0 && aplicavel) {
      assertThat(resultado.elementosVao())
          .filteredOn(elemento -> elemento.tipoElemento().name().equals("CONTRAVERGA"))
          .singleElement()
          .satisfies(
              elemento -> {
                assertThat(elemento.quantidadePecas()).isEqualTo(2);
                assertThat(elemento.memoriaCalculo()).contains("Duas peças pré-fabricadas");
              });
    }
    if (!aplicavel) {
      assertThat(resultado.avaliacaoConfiguracao().estado())
          .isEqualTo(EstadoAvaliacao.CONFIGURACAO_COM_RESSALVAS);
      assertThat(resultado.elementosVao())
          .allMatch(elemento -> elemento.estadoVerificacaoEstrutural().equals("NAO_SE_APLICA"));
    }
  }

  @ParameterizedTest(name = "estado esperado: {0}")
  @MethodSource("cenariosDosTresEstados")
  void deveClassificarCenariosNosTresEstadosSemFalsoPositivo(
      EstadoAvaliacao esperado, List<Abertura> aberturas, boolean comEstrutura) {
    ResultadoAnaliseGeometrica resultado =
        esperado == EstadoAvaliacao.CONFIGURACAO_COERENTE
            ? estruturaCompletaCoerente()
            : comEstrutura
                ? estruturaCompleta("8.00", "BLOCO_CERAMICO", aberturas)
                : service.analisar(bd("8.00"), bd("3.00"), bd("0.09"), "BLOCO_CERAMICO", aberturas);

    assertThat(resultado.avaliacaoConfiguracao().estado()).isEqualTo(esperado);
    assertThat(
            cenariosDosTresEstados()
                .map(argumentos -> (EstadoAvaliacao) argumentos.get()[0])
                .distinct()
                .toList())
        .containsExactlyInAnyOrder(EstadoAvaliacao.values());
    if (esperado == EstadoAvaliacao.CONFIGURACAO_INADEQUADA)
      assertThat(resultado.avaliacaoConfiguracao().impedimentos()).isNotEmpty();
    if (esperado == EstadoAvaliacao.CONFIGURACAO_COM_RESSALVAS)
      assertThat(resultado.avaliacaoConfiguracao().ressalvas()).isNotEmpty();
    if (esperado == EstadoAvaliacao.CONFIGURACAO_COERENTE) {
      assertThat(resultado.avaliacaoConfiguracao().impedimentos()).isEmpty();
      assertThat(resultado.avaliacaoConfiguracao().ressalvas()).isEmpty();
    }
  }

  private ResultadoAnaliseGeometrica estruturaCompleta(
      String comprimento, String material, List<Abertura> aberturas) {
    return service.analisar(
        bd(comprimento),
        bd("3.00"),
        bd("0.09"),
        material,
        aberturas,
        new EntradaViga(
            bd("0.12"),
            bd("25"),
            bd("3.00"),
            bd("24.00"),
            bd("0.12"),
            "RESIDENCIAL_GERAL",
            null,
            bd("0.50"),
            "VARIAVEL"),
        new EntradaPilar(bd("3.00"), "EXTREMIDADE", bd("0.19")));
  }

  private ResultadoAnaliseGeometrica estruturaCompletaCoerente() {
    return service.analisar(
        bd("70.00"),
        bd("3.00"),
        bd("0.09"),
        "BLOCO_CERAMICO",
        List.of(),
        new EntradaViga(bd("0.12"), bd("25"), null, null, null, null, null, null, null),
        new EntradaPilar(bd("3.00"), "EXTREMIDADE", bd("0.19")));
  }

  private static Stream<Arguments> materiaisEAberturas() {
    List<Abertura> umaPorta = List.of(porta("0.90", "2.10", "2.00"));
    List<Abertura> umaJanela = List.of(janela("1.20", "1.00", "4.00", "0.90"));
    List<Abertura> fachada =
        List.of(
            porta("0.90", "2.10", "2.00"),
            janela("1.20", "1.00", "5.00", "0.90"),
            janela("1.20", "1.00", "9.00", "0.90"));
    return Stream.of(
        Arguments.of("BLOCO_CERAMICO", "sem aberturas", List.of(), 0),
        Arguments.of("BLOCO_CERAMICO", "uma porta", umaPorta, 1),
        Arguments.of("BLOCO_CERAMICO", "uma janela", umaJanela, 2),
        Arguments.of("BLOCO_CERAMICO", "fachada", fachada, 5),
        Arguments.of("BLOCO_CONCRETO", "sem aberturas", List.of(), 0),
        Arguments.of("BLOCO_CONCRETO", "fachada", fachada, 5),
        Arguments.of("TABUA_E_MATA_JUNTA", "sem aberturas", List.of(), 0),
        Arguments.of("TABUA_E_MATA_JUNTA", "fachada", fachada, 0));
  }

  private static Stream<Arguments> cenariosDosTresEstados() {
    return Stream.of(
        Arguments.of(EstadoAvaliacao.CONFIGURACAO_INADEQUADA, List.of(), true),
        Arguments.of(EstadoAvaliacao.CONFIGURACAO_COM_RESSALVAS, List.of(), false),
        Arguments.of(
            EstadoAvaliacao.CONFIGURACAO_INADEQUADA, List.of(porta("0.90", "2.10", "4.00")), true),
        Arguments.of(EstadoAvaliacao.CONFIGURACAO_COERENTE, List.of(), true));
  }

  private static Abertura porta(String largura, String altura, String centro) {
    return new Abertura(
        TipoAbertura.PORTA, bd(largura), bd(altura), 1, bd(centro), BigDecimal.ZERO);
  }

  private static Abertura janela(String largura, String altura, String centro, String peitoril) {
    return new Abertura(TipoAbertura.JANELA, bd(largura), bd(altura), 1, bd(centro), bd(peitoril));
  }

  private static BigDecimal bd(String valor) {
    return new BigDecimal(valor);
  }
}
