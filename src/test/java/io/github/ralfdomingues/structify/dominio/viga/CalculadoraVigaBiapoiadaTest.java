package io.github.ralfdomingues.structify.dominio.viga;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CalculadoraVigaBiapoiadaTest {

  private final CalculadoraVigaBiapoiada calculadora = new CalculadoraVigaBiapoiada();

  @Test
  void deveCalcularGeometriaCargasEEsforcosDoCenarioManual() {
    EntradaViga entrada =
        new EntradaViga(
            new BigDecimal("0.12"),
            new BigDecimal("25"),
            new BigDecimal("5.00"),
            new BigDecimal("8.00"),
            null,
            null,
            null,
            new BigDecimal("1.00"),
            "PERMANENTE");

    ResultadoViga resultado =
        calculadora.calcular(entrada, new BigDecimal("1.96"), new BigDecimal("4.00"));

    // h = 0,40 m; q_pp = 0,12 x 0,40 x 25 = 1,20 kN/m;
    // q_laje = 5 x 8 / 4 = 10; q_total = 14,16 kN/m.
    assertThat(resultado.alturaEstimadaSemArredondamento()).isEqualByComparingTo("0.40000000");
    assertThat(resultado.alturaAdotada()).isEqualByComparingTo("0.40");
    assertThat(resultado.cargaCaracteristicaTotal()).isEqualByComparingTo("14.16000000");
    assertThat(resultado.momentoFletorCaracteristicoMaximo()).isEqualByComparingTo("28.32000000");
    assertThat(resultado.cortanteCaracteristicoMaximo()).isEqualByComparingTo("28.32000000");
    assertThat(resultado.reacaoApoioA()).isEqualByComparingTo("28.32000000");
    assertThat(resultado.reacaoApoioB()).isEqualByComparingTo("28.32000000");
    assertThat(resultado.parcelasCarga())
        .extracting(ParcelaCargaViga::codigo)
        .containsExactly("PESO_PROPRIO_VIGA", "PAREDE", "LAJE_PERMANENTE_ADICIONAL", "ADICIONAL");
    assertThat(resultado.resistenciaFlexao().estado()).isEqualTo("CALCULADO_COMPARAVEL");
    assertThat(resultado.resistenciaFlexao().momentoSolicitanteKNm()).isEqualByComparingTo("42.12");
    assertThat(resultado.estadoVerificacaoEstrutural()).isEqualTo("NAO_VERIFICADO");
  }

  @Test
  void deveSelecionarLarguraAutomaticaMinimaQuandoAResistenciaForSuficiente() {
    ResultadoViga resultado =
        calculadora.calcular(
            new EntradaViga(null, new BigDecimal("25"), null, null, null),
            BigDecimal.ZERO,
            new BigDecimal("3"));

    assertThat(resultado.largura()).isEqualByComparingTo("0.12");
    assertThat(resultado.resistenciaFlexao().secaoAtende()).isTrue();
    assertThat(resultado.memoriaCalculo()).contains("selecionada automaticamente");
  }

  @Test
  void deveRetornarMaiorLarguraEAdvertirQuandoBuscaAutomaticaNaoAtender() {
    ResultadoViga resultado =
        calculadora.calcular(
            new EntradaViga(null, new BigDecimal("25"), null, null, null),
            new BigDecimal("100000"),
            new BigDecimal("4"));

    assertThat(resultado.largura()).isEqualByComparingTo("2.00");
    assertThat(resultado.resistenciaFlexao().secaoAtende()).isFalse();
    assertThat(resultado.memoriaCalculo()).contains("não encontrou, até 2,00 m");
  }

  @Test
  void deveArredondarAlturaParaProximoMultiploDeCincoCentimetros() {
    EntradaViga entrada =
        new EntradaViga(new BigDecimal("0.12"), new BigDecimal("25"), null, null, null);

    ResultadoViga resultado =
        calculadora.calcular(entrada, BigDecimal.ZERO, new BigDecimal("3.21"));

    assertThat(resultado.alturaEstimadaSemArredondamento()).isEqualByComparingTo("0.32100000");
    assertThat(resultado.alturaAdotada()).isEqualByComparingTo("0.35");
  }

  @Test
  void deveExigirCargaEAreaDeInfluenciaDaLajeEmConjunto() {
    EntradaViga entrada =
        new EntradaViga(
            new BigDecimal("0.12"), new BigDecimal("25"), new BigDecimal("5"), null, null);

    assertThatThrownBy(() -> calculadora.calcular(entrada, BigDecimal.ZERO, new BigDecimal("4")))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage(
            "A área ligada à viga deve ser informada com a espessura ou a carga conhecida da laje");
  }

  @Test
  void deveCalcularPesoProprioESobrecargaDaLaje() {
    EntradaViga entrada =
        new EntradaViga(
            new BigDecimal("0.12"),
            new BigDecimal("25"),
            new BigDecimal("4"),
            new BigDecimal("8"),
            new BigDecimal("0.10"),
            "RESIDENCIAL_GERAL",
            null,
            null,
            null);
    ResultadoViga resultado = calculadora.calcular(entrada, BigDecimal.ZERO, new BigDecimal("4"));
    assertThat(resultado.parcelasCarga())
        .filteredOn(p -> p.codigo().equals("LAJE_PESO_PROPRIO"))
        .singleElement()
        .satisfies(p -> assertThat(p.valor()).isEqualByComparingTo("5.00000000"));
    assertThat(resultado.parcelasCarga())
        .filteredOn(p -> p.codigo().equals("LAJE_PERMANENTE_ADICIONAL"))
        .singleElement()
        .satisfies(p -> assertThat(p.valor()).isEqualByComparingTo("3.00000000"));
    assertThat(resultado.parcelasCarga())
        .filteredOn(p -> p.codigo().equals("LAJE_SOBRECARGA"))
        .singleElement()
        .satisfies(p -> assertThat(p.valor()).isEqualByComparingTo("3.00000000"));
  }

  @Test
  void deveRejeitarTipoDeUsoDaLajeDesconhecido() {
    EntradaViga entrada =
        new EntradaViga(
            new BigDecimal("0.12"),
            new BigDecimal("25"),
            new BigDecimal("4"),
            new BigDecimal("8"),
            new BigDecimal("0.10"),
            "HOSPITAL_INTERGALACTICO",
            null,
            null,
            null);

    assertThatThrownBy(() -> calculadora.calcular(entrada, BigDecimal.ZERO, new BigDecimal("4")))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("Tipo de uso da laje não reconhecido");
  }

  @Test
  void deveExigirValorQuandoSobrecargaDaLajeForPersonalizada() {
    EntradaViga entrada =
        new EntradaViga(
            new BigDecimal("0.12"),
            new BigDecimal("25"),
            new BigDecimal("4"),
            new BigDecimal("8"),
            new BigDecimal("0.10"),
            "PERSONALIZADO",
            null,
            null,
            null);

    assertThatThrownBy(() -> calculadora.calcular(entrada, BigDecimal.ZERO, new BigDecimal("4")))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("Informe a sobrecarga personalizada da laje");
  }

  @Test
  void deveExigirNaturezaDaCargaAdicional() {
    EntradaViga entrada =
        new EntradaViga(
            new BigDecimal("0.12"),
            new BigDecimal("25"),
            null,
            null,
            null,
            null,
            null,
            new BigDecimal("2"),
            null);

    assertThatThrownBy(() -> calculadora.calcular(entrada, BigDecimal.ZERO, new BigDecimal("4")))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("Informe se a outra carga distribuída é fixa ou variável");
  }

  @Test
  void deveAlertarQuandoCargaConhecidaDaLajeForMenorQueSeuPesoProprio() {
    EntradaViga entrada =
        new EntradaViga(
            new BigDecimal("0.12"),
            new BigDecimal("25"),
            new BigDecimal("2"),
            new BigDecimal("8"),
            new BigDecimal("0.12"),
            null,
            null,
            null,
            null);

    ResultadoViga resultado = calculadora.calcular(entrada, BigDecimal.ZERO, new BigDecimal("4"));

    assertThat(resultado.avisoCargaLaje())
        .contains("menor que o peso próprio calculado pela espessura");
    assertThat(resultado.parcelasCarga())
        .filteredOn(p -> p.codigo().equals("LAJE_PESO_PROPRIO"))
        .singleElement()
        .satisfies(p -> assertThat(p.valor()).isEqualByComparingTo("6.00000000"));
    assertThat(resultado.limiteCargaLaje()).isNotNull();
    assertThat(resultado.limiteCargaLaje().cargaSolicitanteKN()).isPositive();
  }

  @ParameterizedTest(name = "uso {0} -> sobrecarga {1} kN/m2")
  @CsvSource({
    "RESIDENCIAL_GERAL, 1.5",
    "SERVICO_LAVANDERIA, 2.0",
    "VARANDA, 2.5",
    "COBERTURA_MANUTENCAO, 1.0"
  })
  void deveAplicarTodasAsSobrecargasDeUsoControladas(String tipoUso, String sobrecarga) {
    EntradaViga entrada =
        new EntradaViga(
            new BigDecimal("0.12"),
            new BigDecimal("25"),
            new BigDecimal("3"),
            new BigDecimal("8"),
            null,
            tipoUso,
            null,
            null,
            null);

    ResultadoViga resultado = calculadora.calcular(entrada, BigDecimal.ZERO, new BigDecimal("4"));

    assertThat(resultado.parcelasCarga())
        .filteredOn(parcela -> parcela.codigo().equals("LAJE_SOBRECARGA"))
        .singleElement()
        .satisfies(
            parcela ->
                assertThat(parcela.valor())
                    .isEqualByComparingTo(
                        new BigDecimal(sobrecarga).multiply(new BigDecimal("2"))));
  }

  @Test
  void deveCalcularLajeSomentePelaEspessuraESobrecargaPersonalizada() {
    EntradaViga entrada =
        new EntradaViga(
            new BigDecimal("0.12"),
            new BigDecimal("25"),
            null,
            new BigDecimal("8"),
            new BigDecimal("0.12"),
            "PERSONALIZADO",
            new BigDecimal("3.25"),
            new BigDecimal("2"),
            "VARIAVEL");

    ResultadoViga resultado = calculadora.calcular(entrada, BigDecimal.ZERO, new BigDecimal("4"));

    assertThat(resultado.parcelasCarga())
        .anySatisfy(
            parcela -> {
              assertThat(parcela.codigo()).isEqualTo("LAJE_PESO_PROPRIO");
              assertThat(parcela.valor()).isEqualByComparingTo("6.00000000");
            })
        .anySatisfy(
            parcela -> {
              assertThat(parcela.codigo()).isEqualTo("LAJE_SOBRECARGA");
              assertThat(parcela.valor()).isEqualByComparingTo("6.5000000000");
            })
        .anySatisfy(
            parcela -> {
              assertThat(parcela.codigo()).isEqualTo("ADICIONAL");
              assertThat(parcela.natureza()).isEqualTo("VARIAVEL");
            });
  }
}
