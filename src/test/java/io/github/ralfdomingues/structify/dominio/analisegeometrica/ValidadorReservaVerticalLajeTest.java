package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class ValidadorReservaVerticalLajeTest {
  private final ValidadorReservaVerticalLaje validador = new ValidadorReservaVerticalLaje();

  @Test
  void deveRejeitarLajeMaisEspessaQueAAlturaDaParede() {
    assertThatThrownBy(
            () ->
                validador.validar(new BigDecimal("2.80"), new BigDecimal("2.81"), List.of(), true))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("A espessura da laje deve caber dentro da altura total da parede");
  }

  @Test
  void deveAceitarZonaTecnicaQueTerminaExatamenteNoInicioDaLaje() {
    Abertura janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.20"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("2.00"),
            new BigDecimal("1.50"));
    assertThatCode(
            () ->
                validador.validar(
                    new BigDecimal("2.80"), new BigDecimal("0.20"), List.of(janela), true))
        .doesNotThrowAnyException();
  }

  @Test
  void deveRejeitarZonaTecnicaQueInvadeALaje() {
    Abertura janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.20"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("2.00"),
            new BigDecimal("1.51"));
    assertThatThrownBy(
            () ->
                validador.validar(
                    new BigDecimal("2.80"), new BigDecimal("0.20"), List.of(janela), true))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("A abertura e sua zona técnica não podem atravessar a faixa ocupada pela laje");
  }

  @Test
  void reservaDeVergaSoSeAplicaQuandoAParedeEDeAlvenaria() {
    Abertura janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.20"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("2.00"),
            new BigDecimal("1.55"));

    assertThatThrownBy(
            () ->
                validador.validar(
                    new BigDecimal("2.80"), new BigDecimal("0.20"), List.of(janela), true))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("A abertura e sua zona técnica não podem atravessar a faixa ocupada pela laje");
    assertThatCode(
            () ->
                validador.validar(
                    new BigDecimal("2.80"), new BigDecimal("0.20"), List.of(janela), false))
        .doesNotThrowAnyException();
  }
}
