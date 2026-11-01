package io.github.ralfdomingues.structify.dominio.madeira;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CalculadoraVigaMadeiraTest {
  private final CalculadoraVigaMadeira calculadora = new CalculadoraVigaMadeira();

  @Test
  void deveCalcularSolicitacoesSemDeclararResistenciaVerificada() {
    var resultado =
        calculadora.calcular(
            new CalculadoraVigaMadeira.Entrada(
                new BigDecimal("4.00"),
                new BigDecimal("0.06"),
                new BigDecimal("0.16"),
                new BigDecimal("5.3955"),
                List.of(
                    new CalculadoraVigaMadeira.ParcelaCarga(
                        "VEDACAO",
                        "Peso da vedacao",
                        new BigDecimal("1.20"),
                        "PERMANENTE",
                        "Carga recebida"))));

    assertThat(resultado.cargaLinearPesoProprio()).isEqualByComparingTo("0.05179680");
    assertThat(resultado.cargaLinearTotal()).isEqualByComparingTo("1.25179680");
    assertThat(resultado.cargaTotal()).isEqualByComparingTo("5.0071872000");
    assertThat(resultado.momentoFletorMaximo()).isEqualByComparingTo("2.5035936000");
    assertThat(resultado.cortanteMaximo()).isEqualByComparingTo("2.5035936000");
    assertThat(resultado.reacaoApoioA()).isEqualByComparingTo("2.5035936000");
    assertThat(resultado.estadoVerificacaoEstrutural()).isEqualTo("NAO_VERIFICADO");
    assertThat(resultado.momentoPermanenteCaracteristico()).isEqualByComparingTo("2.5035936000");
    assertThat(resultado.momentoVariavelCaracteristico()).isEqualByComparingTo("0");
    assertThat(resultado.resistenciaFlexao().estado()).isEqualTo("CALCULADO_COMPARAVEL");
    assertThat(resultado.resistenciaFlexao().momentoSolicitanteKNm())
        .isEqualByComparingTo("3.2546716800");
    assertThat(resultado.resistenciaFlexao().momentoResistenteKNm())
        .isEqualByComparingTo("1.2544000000");
    assertThat(resultado.resistenciaFlexao().secaoAtende()).isFalse();
    assertThat(resultado.limitacoes()).contains("Nao verifica estabilidade lateral");
  }

  @Test
  void deveConservarCargaTotalNasReacoes() {
    var resultado =
        calculadora.calcular(
            new CalculadoraVigaMadeira.Entrada(
                new BigDecimal("3.50"),
                new BigDecimal("0.08"),
                new BigDecimal("0.18"),
                new BigDecimal("5.3955"),
                List.of(
                    new CalculadoraVigaMadeira.ParcelaCarga(
                        "PISO",
                        "Carga do piso",
                        new BigDecimal("2.40"),
                        "PERMANENTE",
                        "Carga recebida"),
                    new CalculadoraVigaMadeira.ParcelaCarga(
                        "USO",
                        "Sobrecarga de uso",
                        new BigDecimal("1.50"),
                        "VARIAVEL",
                        "Carga recebida"))));

    assertThat(resultado.reacaoApoioA().add(resultado.reacaoApoioB()))
        .isEqualByComparingTo(resultado.cargaTotal());
    assertThat(resultado.parcelasCarga())
        .extracting(CalculadoraVigaMadeira.ParcelaCarga::codigo)
        .containsExactly("PISO", "USO", "PESO_PROPRIO");
    assertThat(resultado.momentoVariavelCaracteristico()).isEqualByComparingTo("2.2968750000");
    assertThat(resultado.resistenciaFlexao().momentoSolicitanteKNm())
        .isEqualByComparingTo(
            resultado
                .momentoPermanenteCaracteristico()
                .multiply(new BigDecimal("1.3"))
                .add(resultado.momentoVariavelCaracteristico().multiply(new BigDecimal("1.4"))));
  }

  @Test
  void deveRejeitarCargaNegativa() {
    var entrada =
        new CalculadoraVigaMadeira.Entrada(
            new BigDecimal("4.00"),
            new BigDecimal("0.06"),
            new BigDecimal("0.16"),
            new BigDecimal("5.3955"),
            List.of(
                new CalculadoraVigaMadeira.ParcelaCarga(
                    "INVALIDA", "Carga invalida", new BigDecimal("-0.01"), "PERMANENTE", "")));

    assertThatThrownBy(() -> calculadora.calcular(entrada))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Cargas recebidas devem ser nao negativas");
  }

  @Test
  void naoDeveAssumirZeroParaNaturezaSemSeparacaoEntreGEPermanente() {
    var resultado =
        calculadora.calcular(
            new CalculadoraVigaMadeira.Entrada(
                new BigDecimal("4"),
                new BigDecimal("0.06"),
                new BigDecimal("0.16"),
                new BigDecimal("5.3955"),
                List.of(
                    new CalculadoraVigaMadeira.ParcelaCarga(
                        "PISO",
                        "Reação agregada",
                        new BigDecimal("1"),
                        "PERMANENTE_E_VARIAVEL",
                        "agregada"))));

    assertThat(resultado.momentoFletorMaximo()).isPositive();
    assertThat(resultado.resistenciaFlexao().estado()).isEqualTo("DADOS_INSUFICIENTES");
    assertThat(resultado.resistenciaFlexao().momentoSolicitanteKNm()).isNull();
    assertThat(resultado.resistenciaFlexao().momentoResistenteKNm()).isNull();
  }

  @Test
  void deveRejeitarVaoDeAcoesNuloOuNaoPositivo() {
    var entradaBase =
        new CalculadoraVigaMadeira.Entrada(
            new BigDecimal("4"),
            new BigDecimal("0.06"),
            new BigDecimal("0.16"),
            new BigDecimal("5.3955"),
            List.of());

    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new CalculadoraVigaMadeira.Entrada(
                        entradaBase.vao(),
                        entradaBase.largura(),
                        entradaBase.altura(),
                        entradaBase.pesoEspecifico(),
                        entradaBase.cargasRecebidas(),
                        null)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Vao das acoes deve ser positivo");
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new CalculadoraVigaMadeira.Entrada(
                        entradaBase.vao(),
                        entradaBase.largura(),
                        entradaBase.altura(),
                        entradaBase.pesoEspecifico(),
                        entradaBase.cargasRecebidas(),
                        new BigDecimal("-0.01"))))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Vao das acoes deve ser positivo");
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new CalculadoraVigaMadeira.Entrada(
                        entradaBase.vao(),
                        entradaBase.largura(),
                        entradaBase.altura(),
                        entradaBase.pesoEspecifico(),
                        entradaBase.cargasRecebidas(),
                        BigDecimal.ZERO)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Vao das acoes deve ser positivo");

    var valido =
        calculadora.calcular(
            new CalculadoraVigaMadeira.Entrada(
                entradaBase.vao(),
                entradaBase.largura(),
                entradaBase.altura(),
                entradaBase.pesoEspecifico(),
                entradaBase.cargasRecebidas(),
                new BigDecimal("4")));
    assertThat(valido.cargaTotal()).isEqualByComparingTo("0.2071872");
  }
}
