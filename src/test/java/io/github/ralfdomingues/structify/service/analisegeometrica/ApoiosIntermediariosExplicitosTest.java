package io.github.ralfdomingues.structify.service.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import io.github.ralfdomingues.structify.dominio.viga.ParcelaCargaViga;
import io.github.ralfdomingues.structify.dominio.viga.ResultadoViga;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.junit.jupiter.api.Test;

class ApoiosIntermediariosExplicitosTest {
  private final AnaliseGeometricaService service = new AnaliseGeometricaService();

  private static BigDecimal b(String value) {
    return new BigDecimal(value);
  }

  private final EntradaViga viga =
      new EntradaViga(
          b("0.60"),
          b("25"),
          b("5"),
          b("15"),
          b("3"),
          b("0.15"),
          "RESIDENCIAL_GERAL",
          null,
          null,
          null);
  private final EntradaPilar pilar = new EntradaPilar(b("2.8"), null, b("0.25"));

  @Test
  void divideVigaNosApoiosDeclaradosEConservaAreaDaLaje() {
    var resultado =
        service.analisar(
            b("8"),
            b("2.8"),
            b("0.09"),
            "BLOCO_CONCRETO",
            List.of(),
            viga,
            pilar,
            List.of(b("2"), b("4"), b("6")));
    assertThat(resultado.distribuicaoEstrutural().paineis())
        .extracting(painel -> painel.comprimento().doubleValue())
        .containsExactly(2.0, 2.0, 2.0, 2.0);
    assertThat(resultado.distribuicaoEstrutural().pilares()).hasSize(5);
    var paineis = resultado.distribuicaoEstrutural().paineis();
    BigDecimal cargaPermanenteLajeTotal = BigDecimal.ZERO;
    BigDecimal cargaVariavelLajeTotal = BigDecimal.ZERO;
    for (var painel : paineis) {
      var vigaPainel = painel.resultadoViga();
      assertThat(vigaPainel).isNotNull();
      BigDecimal areaTributariaEsperada = b("3.75");
      BigDecimal fatorAreaPorVao =
          areaTributariaEsperada.divide(painel.comprimento(), 8, RoundingMode.HALF_UP);
      assertThat(parcela(vigaPainel, "LAJE_PESO_PROPRIO"))
          .isEqualByComparingTo(b("3.75").multiply(fatorAreaPorVao));
      assertThat(parcela(vigaPainel, "LAJE_PERMANENTE_ADICIONAL"))
          .isEqualByComparingTo(b("1.25").multiply(fatorAreaPorVao));
      assertThat(parcela(vigaPainel, "LAJE_SOBRECARGA"))
          .isEqualByComparingTo(b("1.5").multiply(fatorAreaPorVao));
      cargaPermanenteLajeTotal =
          cargaPermanenteLajeTotal.add(
              parcela(vigaPainel, "LAJE_PESO_PROPRIO")
                  .add(parcela(vigaPainel, "LAJE_PERMANENTE_ADICIONAL"))
                  .multiply(painel.comprimento()));
      cargaVariavelLajeTotal =
          cargaVariavelLajeTotal.add(
              parcela(vigaPainel, "LAJE_SOBRECARGA").multiply(painel.comprimento()));
      assertThat(vigaPainel.reacaoApoioA().add(vigaPainel.reacaoApoioB()))
          .isEqualByComparingTo(vigaPainel.cargaCaracteristicaTotal().multiply(vigaPainel.vao()));
    }
    assertThat(cargaPermanenteLajeTotal).isEqualByComparingTo("75.00000000");
    assertThat(cargaVariavelLajeTotal).isEqualByComparingTo("22.50000000");
  }

  private BigDecimal parcela(ResultadoViga resultado, String codigo) {
    return resultado.parcelasCarga().stream()
        .filter(parcela -> parcela.codigo().equals(codigo))
        .map(ParcelaCargaViga::valor)
        .findFirst()
        .orElseThrow(() -> new AssertionError("Parcela ausente: " + codigo));
  }

  @Test
  void recusaPilarSobreAbertura() {
    var porta = new Abertura(TipoAbertura.PORTA, b("0.8"), b("2.1"), 1, b("2"), b("0"));
    assertThatThrownBy(
            () ->
                service.analisar(
                    b("8"),
                    b("2.8"),
                    b("0.09"),
                    "BLOCO_CONCRETO",
                    List.of(porta),
                    viga,
                    pilar,
                    List.of(b("2"), b("4"), b("6"))))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("coincide com uma abertura");
  }

  @Test
  void casaDemonstrativaAtendeAosCriteriosImplementadosNosDoisBlocos() {
    var aberturas =
        List.of(
            List.of(j("1.4", "1.2", "1.2", "0.8"), p("3", "0.9"), j("6.4", "1.2", "1.2", "0.8")),
            List.of(j("1.5", "1.2", "1.2", "0.8")),
            List.of(
                j("1.8", "1.2", "1.2", "0.8"),
                j("5.25", "1.2", "1.2", "0.8"),
                j("7", "0.6", "0.6", "1.5")),
            List.of(j("4.5", "1.2", "1.2", "0.8")),
            List.of(p("1.3", "0.8"), p("5", "0.8"), p("7", "0.8")),
            List.of(p("1.5", "0.8")));
    String[] comprimentos = {"8", "6", "8", "6", "8", "6"};
    String[] largurasViga = {"0.35", "0.30", "0.35", "0.30", "0.60", "0.60"};
    String[] areas = {"7.5", "4.5", "7.5", "4.5", "15", "9"};
    for (String material : List.of("BLOCO_CERAMICO", "BLOCO_CONCRETO")) {
      for (int i = 0; i < comprimentos.length; i++) {
        var entrada =
            new EntradaViga(
                b(largurasViga[i]),
                b("25"),
                b("5"),
                b(areas[i]),
                b("3"),
                b("0.15"),
                "RESIDENCIAL_GERAL",
                null,
                null,
                null);
        var apoios =
            i == 4 ? List.of(b("2"), b("4"), b("6")) : List.of(b(i == 0 || i == 2 ? "4" : "3"));
        var resultado =
            service.analisar(
                b(comprimentos[i]),
                b("2.8"),
                b("0.09"),
                material,
                aberturas.get(i),
                entrada,
                pilar,
                apoios);
        assertThat(resultado.avaliacaoConfiguracao().impedimentos())
            .as(material + " parede " + i)
            .isEmpty();
      }
    }
  }

  private static Abertura j(String centro, String largura, String altura, String base) {
    return new Abertura(TipoAbertura.JANELA, b(largura), b(altura), 1, b(centro), b(base));
  }

  private static Abertura p(String centro, String largura) {
    return new Abertura(TipoAbertura.PORTA, b(largura), b("2.1"), 1, b(centro), b("0"));
  }
}
