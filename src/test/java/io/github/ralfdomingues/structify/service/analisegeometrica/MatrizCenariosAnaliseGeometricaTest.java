package io.github.ralfdomingues.structify.service.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class MatrizCenariosAnaliseGeometricaTest {

  private static final BigDecimal COMPRIMENTO = new BigDecimal("8.00");
  private static final BigDecimal ALTURA = new BigDecimal("3.00");
  private static final BigDecimal ESPESSURA_ALVENARIA = new BigDecimal("0.09");
  private static final BigDecimal ESPESSURA_MADEIRA = new BigDecimal("0.13");
  private final AnaliseGeometricaService service = new AnaliseGeometricaService();

  @ParameterizedTest(name = "{0} - {1}")
  @MethodSource("cenariosValidosPorMaterial")
  void deveCalcularCenariosValidosParaTodosOsMateriais(
      String nomeCenario,
      String material,
      List<Abertura> aberturas,
      String areaPortas,
      String areaJanelas,
      String areaAberturas,
      String areaLiquida,
      String volume,
      String estimativa,
      String unidade) {
    ResultadoAnaliseGeometrica resultado =
        service.analisar(
            COMPRIMENTO,
            ALTURA,
            material.equals("TABUA_E_MATA_JUNTA") ? ESPESSURA_MADEIRA : ESPESSURA_ALVENARIA,
            material,
            aberturas);

    assertThat(resultado.areaBruta()).isEqualByComparingTo("24.00");
    assertThat(resultado.areaPortas()).isEqualByComparingTo(areaPortas);
    assertThat(resultado.areaJanelas()).isEqualByComparingTo(areaJanelas);
    assertThat(resultado.areaAberturas()).isEqualByComparingTo(areaAberturas);
    assertThat(resultado.areaLiquida()).isEqualByComparingTo(areaLiquida);
    BigDecimal volumeEsperado =
        material.equals("TABUA_E_MATA_JUNTA")
            ? new BigDecimal(volume)
            : new BigDecimal(areaLiquida).multiply(ESPESSURA_ALVENARIA);
    assertThat(resultado.volume()).isEqualByComparingTo(volumeEsperado);
    assertThat(resultado.estimativaMaterial().codigoMaterial()).isEqualTo(material);
    assertThat(resultado.estimativaMaterial().quantidade()).isEqualByComparingTo(estimativa);
    assertThat(resultado.estimativaMaterial().unidade()).isEqualTo(unidade);
  }

  @Test
  void deveUsarEspessuraSinapiAdotadaNaGeometriaEManterAvisoDaInformada() {
    ResultadoAnaliseGeometrica resultado =
        service.analisar(
            new BigDecimal("4.00"),
            new BigDecimal("3.00"),
            new BigDecimal("0.13"),
            "BLOCO_CERAMICO",
            List.of());

    assertThat(resultado.volume()).isEqualByComparingTo("1.6800");
    assertThat(resultado.estimativaMaterial().espessuraReferenciaMetros())
        .isEqualByComparingTo("0.14");
    assertThat(resultado.estimativaMaterial().aviso()).contains("13 cm", "14 cm");
  }

  @Test
  void deveAceitarAberturasQueOcupamExatamenteTodoOComprimento() {
    ResultadoAnaliseGeometrica resultado =
        service.analisar(
            new BigDecimal("4.00"),
            new BigDecimal("3.00"),
            ESPESSURA_ALVENARIA,
            "BLOCO_CERAMICO",
            List.of(porta("0.80", "2.10", 2), janela("1.20", "1.00", 2)));

    assertThat(resultado.areaAberturas()).isEqualByComparingTo("5.7600");
    assertThat(resultado.areaLiquida()).isEqualByComparingTo("6.2400");
  }

  @Test
  void deveRejeitarConflitoDoCenarioDeParede24Por24() {
    assertThatThrownBy(
            () ->
                service.analisar(
                    new BigDecimal("24.00"),
                    new BigDecimal("24.00"),
                    ESPESSURA_ALVENARIA,
                    "BLOCO_CERAMICO",
                    List.of(porta("1.00", "24.00", 1), janela("24.00", "1.00", 1))))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("soma das larguras");
  }

  @ParameterizedTest
  @MethodSource("cenariosInvalidos")
  void deveRejeitarDimensoesEQuantidadesQueNaoCabem(
      String nomeCenario,
      BigDecimal comprimento,
      BigDecimal altura,
      List<Abertura> aberturas,
      String mensagem) {
    assertThatThrownBy(
            () ->
                service.analisar(
                    comprimento, altura, ESPESSURA_ALVENARIA, "BLOCO_CONCRETO", aberturas))
        .as(nomeCenario)
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining(mensagem);
  }

  private static Stream<Arguments> cenariosValidosPorMaterial() {
    return Stream.of(
            cenario(
                "sem aberturas", List.of(), "0", "0", "0", "24.00", "3.1200", "671", "321", "27"),
            cenario(
                "uma porta",
                List.of(porta("0.80", "2.10", 1)),
                "1.6800",
                "0",
                "1.6800",
                "22.3200",
                "2.901600",
                "632",
                "304",
                "25"),
            cenario(
                "uma janela",
                List.of(janela("1.20", "1.00", 1)),
                "0",
                "1.2000",
                "1.2000",
                "22.8000",
                "2.964000",
                "646",
                "311",
                "26"),
            cenario(
                "uma porta e uma janela",
                List.of(porta("0.80", "2.10", 1), janela("1.20", "1.00", 1)),
                "1.6800",
                "1.2000",
                "2.8800",
                "21.1200",
                "2.745600",
                "598",
                "288",
                "24"),
            cenario(
                "varias portas e janelas",
                List.of(porta("0.80", "2.10", 2), janela("1.20", "1.00", 2)),
                "3.3600",
                "2.4000",
                "5.7600",
                "18.2400",
                "2.371200",
                "517",
                "249",
                "21"),
            cenario(
                "portas de tamanhos diferentes",
                List.of(porta("0.80", "2.10", 1), porta("1.20", "2.40", 1)),
                "4.5600",
                "0",
                "4.5600",
                "19.4400",
                "2.527200",
                "551",
                "265",
                "22"))
        .flatMap(stream -> stream);
  }

  private static Stream<Arguments> cenario(
      String nome,
      List<Abertura> aberturas,
      String areaPortas,
      String areaJanelas,
      String areaAberturas,
      String areaLiquida,
      String volume,
      String estimativaCeramico,
      String estimativaConcreto,
      String estimativaMadeira) {
    return Stream.of(
        Arguments.of(
            nome,
            "BLOCO_CERAMICO",
            aberturas,
            areaPortas,
            areaJanelas,
            areaAberturas,
            areaLiquida,
            volume,
            estimativaCeramico,
            "un"),
        Arguments.of(
            nome,
            "BLOCO_CONCRETO",
            aberturas,
            areaPortas,
            areaJanelas,
            areaAberturas,
            areaLiquida,
            volume,
            estimativaConcreto,
            "un"),
        Arguments.of(
            nome,
            "TABUA_E_MATA_JUNTA",
            aberturas,
            areaPortas,
            areaJanelas,
            areaAberturas,
            areaLiquida,
            volume,
            estimativaMadeira,
            "un"));
  }

  private static Stream<Arguments> cenariosInvalidos() {
    return Stream.of(
        Arguments.of(
            "porta mais larga",
            bd("2.00"),
            bd("3.00"),
            List.of(porta("2.01", "2.10", 1)),
            "largura"),
        Arguments.of(
            "janela mais alta",
            bd("4.00"),
            bd("2.00"),
            List.of(janela("1.20", "2.01", 1)),
            "altura"),
        Arguments.of(
            "quantidade de portas excede largura",
            bd("2.00"),
            bd("3.00"),
            List.of(porta("0.80", "2.10", 3)),
            "soma das larguras"),
        Arguments.of(
            "portas diferentes entram em conflito",
            bd("2.00"),
            bd("3.00"),
            List.of(porta("0.80", "2.10", 1), porta("1.30", "2.40", 1)),
            "soma das larguras"),
        Arguments.of(
            "porta e janela entram em conflito",
            bd("2.00"),
            bd("3.00"),
            List.of(porta("0.80", "2.10", 1), janela("1.30", "1.00", 1)),
            "soma das larguras"));
  }

  private static Abertura porta(String largura, String altura, int quantidade) {
    return new Abertura(TipoAbertura.PORTA, bd(largura), bd(altura), quantidade);
  }

  private static Abertura janela(String largura, String altura, int quantidade) {
    return new Abertura(TipoAbertura.JANELA, bd(largura), bd(altura), quantidade);
  }

  private static BigDecimal bd(String valor) {
    return new BigDecimal(valor);
  }
}
