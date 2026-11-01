package io.github.ralfdomingues.structify.service.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.dominio.avaliacao.EstadoAvaliacao;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class MatrizPermutacoesElementosVaoTest {

  private final AnaliseGeometricaService service = new AnaliseGeometricaService();

  @ParameterizedTest(name = "ordem valida {0}")
  @MethodSource("seisPermutacoes")
  void devePreservarVergasContravergasEPilaresNasSeisOrdens(String ordem, int[] indices) {
    List<Abertura> aberturas =
        permutar(
            indices,
            List.of(
                porta("0.90", "2.10", "1.20"),
                janela("1.00", "1.00", "6.00", "1.00"),
                janela("0.80", "1.20", "10.00", "0.80")));

    var resultado = analisar(aberturas);

    assertThat(resultado.elementosVao())
        .hasSize(5)
        .allSatisfy(
            elemento -> {
              assertThat(elemento.aplicavel()).isTrue();
              assertThat(elemento.cabeNaParede()).isTrue();
            });
    assertThat(resultado.avaliacaoConfiguracao().estado())
        .isEqualTo(EstadoAvaliacao.CONFIGURACAO_COERENTE);
    assertThat(resultado.avaliacaoConfiguracao().impedimentos()).isEmpty();
    assertThat(resultado.avaliacaoConfiguracao().ressalvas()).isEmpty();
  }

  @ParameterizedTest(name = "ordem com contraverga junto ao pilar {0}")
  @MethodSource("seisPermutacoes")
  void deveDetectarContravergaProximaAoPilarNasSeisOrdens(String ordem, int[] indices) {
    List<Abertura> aberturas =
        permutar(
            indices,
            List.of(
                janela("1.00", "1.00", "3.35", "1.00"),
                porta("0.90", "2.10", "6.00"),
                janela("0.80", "1.20", "10.00", "0.80")));

    var resultado = analisar(aberturas);

    assertThat(resultado.avaliacaoConfiguracao().estado())
        .isEqualTo(EstadoAvaliacao.CONFIGURACAO_INADEQUADA);
    assertThat(resultado.avaliacaoConfiguracao().impedimentos())
        .noneMatch(motivo -> motivo.contains("atravessa a seção física de um pilar"))
        .anyMatch(
            motivo -> motivo.startsWith("Contraverga") && motivo.contains("5 cm até um apoio"));
  }

  private io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica
      analisar(List<Abertura> aberturas) {
    return service.analisar(
        bd("12.00"),
        bd("3.00"),
        bd("0.09"),
        "BLOCO_CERAMICO",
        aberturas,
        new EntradaViga(bd("0.12"), bd("25"), null, null, null),
        new EntradaPilar(bd("3.00"), "EXTREMIDADE", bd("0.19")));
  }

  private static List<Abertura> permutar(int[] indices, List<Abertura> aberturas) {
    return Stream.of(indices)
        .flatMapToInt(java.util.Arrays::stream)
        .mapToObj(aberturas::get)
        .toList();
  }

  private static Stream<Arguments> seisPermutacoes() {
    return Stream.of(
        Arguments.of("ABC", new int[] {0, 1, 2}), Arguments.of("ACB", new int[] {0, 2, 1}),
        Arguments.of("BAC", new int[] {1, 0, 2}), Arguments.of("BCA", new int[] {1, 2, 0}),
        Arguments.of("CAB", new int[] {2, 0, 1}), Arguments.of("CBA", new int[] {2, 1, 0}));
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
