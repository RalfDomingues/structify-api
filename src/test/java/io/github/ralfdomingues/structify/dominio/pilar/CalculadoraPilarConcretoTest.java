package io.github.ralfdomingues.structify.dominio.pilar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.viga.CalculadoraVigaBiapoiada;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import io.github.ralfdomingues.structify.dominio.viga.ResultadoViga;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CalculadoraPilarConcretoTest {

  private final CalculadoraPilarConcreto calculadora = new CalculadoraPilarConcreto();

  @Test
  void deveComporSolicitacaoEAdotarSecaoMinimaUsual() {
    ResultadoViga viga =
        new CalculadoraVigaBiapoiada()
            .calcular(
                new EntradaViga(
                    new BigDecimal("0.12"),
                    new BigDecimal("25"),
                    new BigDecimal("4"),
                    new BigDecimal("8"),
                    new BigDecimal("0.10"),
                    "RESIDENCIAL_GERAL",
                    null,
                    null,
                    null),
                new BigDecimal("1.96"),
                new BigDecimal("4"));

    ResultadoPilar resultado =
        calculadora.calcular(new EntradaPilar(new BigDecimal("2.80"), "INTERMEDIARIO", null), viga);

    // Reações de cálculo: viga 3,24 + parede 5,88 + laje permanente 24 + uso 9 = 42,12 kN.
    // Seção 19 x 19 cm: peso próprio = 0,0361 x 2,80 x 25 = 2,527 kN.
    assertThat(resultado.solicitacaoVigaDeCalculo()).isEqualByComparingTo("42.1200000000");
    assertThat(resultado.pesoProprioPilarCaracteristico()).isEqualByComparingTo("2.52700000");
    assertThat(resultado.solicitacaoTotalDeCalculo()).isEqualByComparingTo("45.531450000000");
    assertThat(resultado.areaAdotada()).isEqualByComparingTo("0.0361");
    assertThat(resultado.menorDimensao()).isEqualByComparingTo("0.19");
    assertThat(resultado.maiorDimensao()).isEqualByComparingTo("0.19");
    assertThat(resultado.limiteCarga().cargaSolicitanteKN())
        .isEqualByComparingTo(resultado.solicitacaoTotalDeCalculo());
    assertThat(resultado.limiteCarga().limiteResistenteKN()).isGreaterThan(BigDecimal.ZERO);
    assertThat(resultado.estadoVerificacaoEstrutural()).isEqualTo("NAO_VERIFICADO");
  }

  @Test
  void deveAplicarGammaNNaFaixaExcepcional() {
    ResultadoViga viga =
        new CalculadoraVigaBiapoiada()
            .calcular(
                new EntradaViga(new BigDecimal("0.12"), new BigDecimal("25"), null, null, null),
                new BigDecimal("1.96"),
                new BigDecimal("4"));

    ResultadoPilar resultado =
        calculadora.calcular(
            new EntradaPilar(new BigDecimal("2.80"), "EXTREMIDADE", new BigDecimal("0.14")), viga);

    assertThat(resultado.coeficienteAdicionalGammaN()).isEqualByComparingTo("1.25");
    assertThat(resultado.menorDimensao()).isEqualByComparingTo("0.14");
    // A seção mínima de 0,0360 m² exige 0,0360 / 0,14 = 0,257142... m;
    // arredondando a dimensão construtiva para cima em centímetros: 0,26 m.
    assertThat(resultado.maiorDimensao()).isEqualByComparingTo("0.26000000");
    assertThat(resultado.areaAdotada()).isEqualByComparingTo("0.0364");
  }

  @Test
  void deveRejeitarDimensaoAbaixoDoMinimoAbsoluto() {
    ResultadoViga viga =
        new CalculadoraVigaBiapoiada()
            .calcular(
                new EntradaViga(new BigDecimal("0.12"), new BigDecimal("25"), null, null, null),
                BigDecimal.ZERO,
                new BigDecimal("4"));

    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new EntradaPilar(new BigDecimal("2.8"), "CANTO", new BigDecimal("0.13")), viga))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("14 cm");
  }

  @Test
  void deveExigirAoMenosUmaVigaConectada() {
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new EntradaPilar(new BigDecimal("2.8"), "CANTO", null), List.of()))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("O pilar exige ao menos uma viga conectada");
  }

  @Test
  void deveRespeitarNaturezaExplicitaEAvaliarNaturezaAusenteComoPermanente() {
    ResultadoPilar resultado =
        calculadora.calcular(
            new EntradaPilar(new BigDecimal("2.8"), "INTERMEDIARIO", null),
            new BigDecimal("25"),
            List.of(
                new AcaoCaracteristicaPilar(
                    "PESO_PROPRIO_VIGA", "Ação variável", new BigDecimal("2"), "VARIAVEL"),
                new AcaoCaracteristicaPilar(
                    "PESO_PROPRIO_VIGA",
                    "Natureza ausente",
                    new BigDecimal("2"),
                    "NAO_INFORMADA")));

    assertThat(resultado.parcelasSolicitacao().get(0).coeficientePonderacao())
        .isEqualByComparingTo("1.50");
    assertThat(resultado.parcelasSolicitacao().get(0).naturezaConsiderada()).isEqualTo("VARIAVEL");
    assertThat(resultado.parcelasSolicitacao().get(0).naturezaAssumida()).isFalse();
    assertThat(resultado.parcelasSolicitacao().get(1).coeficientePonderacao())
        .isEqualByComparingTo("1.35");
    assertThat(resultado.parcelasSolicitacao().get(1).naturezaConsiderada())
        .isEqualTo("PERMANENTE");
    assertThat(resultado.parcelasSolicitacao().get(1).naturezaAssumida()).isTrue();
  }

  @Test
  void deveRejeitarAlturaLivreNulaOuNegativa() {
    ResultadoViga viga = criarViga("25");

    assertThatThrownBy(
            () -> calculadora.calcular(new EntradaPilar(BigDecimal.ZERO, "CANTO", null), viga))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("A altura livre do pilar deve ser maior que zero");
  }

  @Test
  void deveRejeitarPosicaoDesconhecida() {
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new EntradaPilar(new BigDecimal("2.8"), "CENTRO_MAGICO", null),
                    criarViga("25")))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("A posição do pilar deve ser intermediário, extremidade ou canto");
  }

  @Test
  void deveRejeitarClasseDeConcretoForaDoRecorteDaRegra() {
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new EntradaPilar(new BigDecimal("2.8"), "CANTO", null), criarViga("32")))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("C20 a C50");
  }

  @Test
  void deveRejeitarClassesDeConcretoDiferentesNasVigasConectadas() {
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new EntradaPilar(new BigDecimal("2.8"), "CANTO", null),
                    List.of(criarViga("25"), criarViga("30"))))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("As vigas conectadas ao mesmo pilar devem usar a mesma classe de concreto");
  }

  @Test
  void deveComporAcoesDeVigaELajeSemPerderOrigemNemDuplicarPesoDoPilar() {
    ResultadoPilar resultado =
        calculadora.calcular(
            new EntradaPilar(new BigDecimal("2.8"), "INTERMEDIARIO", null),
            new BigDecimal("25"),
            List.of(
                new AcaoCaracteristicaPilar(
                    "PESO_PROPRIO_VIGA", "Peso da viga", new BigDecimal("2"), "PERMANENTE"),
                new AcaoCaracteristicaPilar(
                    "LAJE_SOBRECARGA", "Sobrecarga da laje", new BigDecimal("10"), "VARIAVEL")));

    assertThat(resultado.parcelasSolicitacao())
        .extracting(ParcelaSolicitacaoPilar::codigo)
        .containsExactly("PESO_PROPRIO_VIGA", "LAJE_SOBRECARGA", "PESO_PROPRIO_PILAR");
    assertThat(resultado.parcelasSolicitacao().get(0).coeficientePonderacao())
        .isEqualByComparingTo("1.35");
    assertThat(resultado.parcelasSolicitacao().get(1).coeficientePonderacao())
        .isEqualByComparingTo("1.50");
    assertThat(resultado.parcelasSolicitacao().get(2).naturezaConsiderada())
        .isEqualTo("PERMANENTE");
    assertThat(resultado.parcelasSolicitacao().get(2).naturezaAssumida()).isFalse();
    assertThat(resultado.solicitacaoVigaDeCalculo()).isEqualByComparingTo("17.70");
    assertThat(resultado.solicitacaoTotalDeCalculo()).isEqualByComparingTo("21.111450000");
  }

  private ResultadoViga criarViga(String fck) {
    return new CalculadoraVigaBiapoiada()
        .calcular(
            new EntradaViga(new BigDecimal("0.12"), new BigDecimal(fck), null, null, null),
            BigDecimal.ZERO,
            new BigDecimal("4"));
  }
}
