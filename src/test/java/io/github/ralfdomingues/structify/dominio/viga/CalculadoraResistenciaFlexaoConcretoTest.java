package io.github.ralfdomingues.structify.dominio.viga;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CalculadoraResistenciaFlexaoConcretoTest {
  private final CalculadoraResistenciaFlexaoConcreto calculadora =
      new CalculadoraResistenciaFlexaoConcreto();

  @Test
  void confereOraculoIndependenteParaSecaoRetangularC25ComDuasBarrasDeOito() {
    // As=2*pi*8^2/4; d=400-30-6.3-4=359.7 mm; x=As*fyd/(0.85*0.8*fcd*b).
    // MRd=As*fyd*(d-0.4x)=15.1977 kN.m, calculado fora da implementacao.
    var r =
        calculadora.calcular(
            new BigDecimal("0.12"),
            new BigDecimal("0.40"),
            new BigDecimal("25"),
            new BigDecimal("1"),
            BigDecimal.ZERO,
            BigDecimal.ZERO);
    assertThat(r.estado()).isEqualTo("CALCULADO_COMPARAVEL");
    assertThat(r.quantidadeBarras()).isEqualTo(2);
    assertThat(r.diametroBarrasMm()).isEqualByComparingTo("8");
    assertThat(r.areaAcoMm2())
        .isCloseTo(
            new BigDecimal("100.53096491"),
            org.assertj.core.data.Offset.offset(new BigDecimal("0.00000001")));
    assertThat(r.momentoResistenteKNm())
        .isCloseTo(
            new BigDecimal("15.19772139"),
            org.assertj.core.data.Offset.offset(new BigDecimal("0.00000002")));
    assertThat(r.momentoSolicitanteKNm()).isEqualByComparingTo("1.35");
  }

  @Test
  void selecionaArmaduraNaIgualdadeDaResistenciaETransicionaAcimaDoLimite() {
    // O momento resistente de 2 barras de 8 mm foi calculado independentemente no caso acima.
    var abaixo =
        calculadora.calcularParaMomentoDeCalculo(
            new BigDecimal("0.12"),
            new BigDecimal("0.40"),
            new BigDecimal("25"),
            new BigDecimal("15.19772138"),
            null);
    var igualdade =
        calculadora.calcularParaMomentoDeCalculo(
            new BigDecimal("0.12"),
            new BigDecimal("0.40"),
            new BigDecimal("25"),
            new BigDecimal("15.19772139"),
            null);
    var acima =
        calculadora.calcularParaMomentoDeCalculo(
            new BigDecimal("0.12"),
            new BigDecimal("0.40"),
            new BigDecimal("25"),
            new BigDecimal("15.19772140"),
            null);

    assertThat(abaixo.secaoAtende()).isTrue();
    assertThat(abaixo.areaAcoMm2()).isPositive();
    assertThat(igualdade.secaoAtende()).isTrue();
    assertThat(igualdade.areaAcoMm2()).isEqualByComparingTo(abaixo.areaAcoMm2());
    assertThat(igualdade.momentoResistenteKNm()).isEqualByComparingTo("15.19772139");
    assertThat(acima.secaoAtende()).isTrue();
    assertThat(acima.areaAcoMm2()).isGreaterThan(igualdade.areaAcoMm2());
    assertThat(acima.momentoResistenteKNm()).isGreaterThanOrEqualTo(acima.momentoSolicitanteKNm());
  }

  @Test
  void naoFabricaResistenciaParaClasseNaoTabuladaNoPerfil() {
    var r =
        calculadora.calcular(
            new BigDecimal("0.12"),
            new BigDecimal("0.40"),
            new BigDecimal("55"),
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO);
    assertThat(r.estado()).isEqualTo("DADOS_INSUFICIENTES");
    assertThat(r.momentoResistenteKNm()).isNull();
  }

  @ParameterizedTest
  @CsvSource({"20, 72.00", "35, 78.72", "45, 93.12", "50, 99.84"})
  void classesTabuladasRecalculamArmaduraMinimaDaMesmaSecao(String fck, String areaMinima) {
    var resultado =
        calculadora.calcular(
            new BigDecimal("0.12"),
            new BigDecimal("0.40"),
            new BigDecimal(fck),
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO);
    assertThat(resultado.estado()).isEqualTo("CALCULADO_COMPARAVEL");
    assertThat(resultado.areaMinimaMm2()).isEqualByComparingTo(areaMinima);
    assertThat(resultado.momentoResistenteKNm()).isPositive();
  }

  @Test
  void deveConverterSolicitacaoELimiteParaCargaEquivalenteNoMesmoVao() {
    var atende =
        calculadora.calcular(
            new BigDecimal("0.12"),
            new BigDecimal("0.40"),
            new BigDecimal("25"),
            new BigDecimal("1"),
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            new BigDecimal("4"));
    var falha =
        calculadora.calcular(
            new BigDecimal("0.12"),
            new BigDecimal("0.40"),
            new BigDecimal("25"),
            new BigDecimal("300"),
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            new BigDecimal("4"));

    assertThat(atende.cargaSolicitanteEquivalenteKN()).isEqualByComparingTo("2.70000000");
    assertThat(atende.limiteCargaEquivalenteKN())
        .isCloseTo(
            new BigDecimal("30.39544278"),
            org.assertj.core.data.Offset.offset(new BigDecimal("0.00000003")));
    assertThat(atende.secaoAtende()).isTrue();
    assertThat(falha.secaoAtende()).isFalse();
    assertThat(falha.limiteCargaEquivalenteKN()).isGreaterThan(atende.limiteCargaEquivalenteKN());
  }

  @Test
  void deveEscolherArmaduraParaMomentoSolicitanteSemAumentarSecaoArtificialmente() {
    var leve =
        calculadora.calcularParaMomentoDeCalculo(
            new BigDecimal("0.19"),
            new BigDecimal("0.40"),
            new BigDecimal("25"),
            new BigDecimal("10"),
            new BigDecimal("6"));
    var solicitado =
        calculadora.calcularParaMomentoDeCalculo(
            new BigDecimal("0.19"),
            new BigDecimal("0.40"),
            new BigDecimal("25"),
            new BigDecimal("79.14"),
            new BigDecimal("6"));
    var inviavel =
        calculadora.calcularParaMomentoDeCalculo(
            new BigDecimal("0.19"),
            new BigDecimal("0.40"),
            new BigDecimal("25"),
            new BigDecimal("300"),
            new BigDecimal("6"));
    var vaoSeisMetrosEstreito =
        calculadora.calcularParaMomentoDeCalculo(
            new BigDecimal("0.12"),
            new BigDecimal("0.60"),
            new BigDecimal("25"),
            new BigDecimal("136.54"),
            new BigDecimal("6"));
    var vaoSeisMetros =
        calculadora.calcularParaMomentoDeCalculo(
            new BigDecimal("0.19"),
            new BigDecimal("0.60"),
            new BigDecimal("25"),
            new BigDecimal("136.54"),
            new BigDecimal("6"));

    assertThat(leve.secaoAtende()).isTrue();
    assertThat(solicitado.secaoAtende()).isTrue();
    assertThat(solicitado.momentoResistenteKNm()).isGreaterThanOrEqualTo(new BigDecimal("79.14"));
    assertThat(solicitado.areaAcoMm2()).isGreaterThan(leve.areaAcoMm2());
    assertThat(inviavel.secaoAtende()).isFalse();
    assertThat(inviavel.momentoResistenteKNm())
        .isGreaterThanOrEqualTo(solicitado.momentoResistenteKNm());
    assertThat(vaoSeisMetrosEstreito.secaoAtende()).isFalse();
    assertThat(vaoSeisMetrosEstreito.camadas()).isLessThanOrEqualTo(2);
    assertThat(vaoSeisMetros.secaoAtende()).isTrue();
    assertThat(vaoSeisMetros.momentoResistenteKNm())
        .isGreaterThanOrEqualTo(new BigDecimal("136.54"));
    assertThat(vaoSeisMetros.camadas()).isLessThanOrEqualTo(2);
  }

  @Test
  void deveRejeitarGeometriaMomentoOuVaoInvalido() {
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    BigDecimal.ZERO,
                    new BigDecimal("0.40"),
                    new BigDecimal("25"),
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("0.12"),
                    new BigDecimal("0.40"),
                    new BigDecimal("25"),
                    new BigDecimal("-1"),
                    BigDecimal.ZERO,
                    BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("0.12"),
                    new BigDecimal("0.40"),
                    new BigDecimal("25"),
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void deveRejeitarCamposObrigatoriosNulosESemExigirVaoOpcional() {
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    null,
                    new BigDecimal("0.40"),
                    new BigDecimal("25"),
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Geometria e fck devem ser positivos");
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("0.12"),
                    null,
                    new BigDecimal("25"),
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Geometria e fck devem ser positivos");
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("0.12"),
                    new BigDecimal("0.40"),
                    null,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Geometria e fck devem ser positivos");
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("0.12"),
                    new BigDecimal("0.40"),
                    new BigDecimal("25"),
                    null,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Momentos caracteristicos devem ser nao negativos");
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("0.12"),
                    new BigDecimal("0.40"),
                    new BigDecimal("25"),
                    BigDecimal.ZERO,
                    null,
                    BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Momentos caracteristicos devem ser nao negativos");
    assertThatThrownBy(
            () ->
                calculadora.calcular(
                    new BigDecimal("0.12"),
                    new BigDecimal("0.40"),
                    new BigDecimal("25"),
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Momentos caracteristicos devem ser nao negativos");

    var semVaoOpcional =
        calculadora.calcular(
            new BigDecimal("0.12"),
            new BigDecimal("0.40"),
            new BigDecimal("25"),
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO);
    assertThat(semVaoOpcional.estado()).isEqualTo("CALCULADO_COMPARAVEL");
  }
}
