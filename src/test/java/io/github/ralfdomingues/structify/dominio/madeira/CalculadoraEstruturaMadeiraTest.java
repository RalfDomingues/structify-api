package io.github.ralfdomingues.structify.dominio.madeira;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CalculadoraEstruturaMadeiraTest {
  @Test
  void deveConservarPesoDaVedacaoEVigasAteOsPilaresSemDuplicarParedeNoFrechal() {
    var parametros =
        new InventarioEstruturaMadeira.Parametros(
            new BigDecimal("0.06"),
            new BigDecimal("0.16"),
            new BigDecimal("0.12"),
            new BigDecimal("0.12"),
            new BigDecimal("5.3955"));
    var inventario =
        InventarioEstruturaMadeira.calcular(
            List.of(BigDecimal.ZERO, new BigDecimal("3.00"), new BigDecimal("8.00")),
            new BigDecimal("3.00"),
            parametros);
    var pesosVedacao = List.of(new BigDecimal("2.00"), new BigDecimal("3.00"));

    var resultado = new CalculadoraEstruturaMadeira().calcular(inventario, pesosVedacao);

    assertThat(resultado.baldrames()).hasSize(2);
    assertThat(resultado.frechais()).hasSize(2);
    assertThat(resultado.baldrames().getFirst().vao()).isEqualByComparingTo("2.98");
    assertThat(resultado.frechais())
        .allSatisfy(
            frechal ->
                assertThat(frechal.parcelasCarga())
                    .extracting(CalculadoraVigaMadeira.ParcelaCarga::codigo)
                    .containsExactly("PESO_PROPRIO"));
    BigDecimal cargasNosPilares =
        resultado.cargasAxiaisPilares().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    assertThat(cargasNosPilares)
        .isEqualByComparingTo(inventario.pesoProprioTotal().add(new BigDecimal("5.00")));
    assertThat(resultado.estadoVerificacaoEstrutural()).isEqualTo("NAO_VERIFICADO");
  }

  @Test
  void deveManterParcelasPermanentesEVariaveisDoPisoAteOFrechal() {
    var parametros =
        new InventarioEstruturaMadeira.Parametros(
            new BigDecimal("0.06"),
            new BigDecimal("0.16"),
            new BigDecimal("0.12"),
            new BigDecimal("0.12"),
            new BigDecimal("5.3955"));
    var inventario =
        InventarioEstruturaMadeira.calcular(
            new BigDecimal("4"), new BigDecimal("3"), 1, parametros);
    var resultado =
        new CalculadoraEstruturaMadeira()
            .calcular(
                inventario,
                List.of(new BigDecimal("2")),
                List.of(new BigDecimal("1.20")),
                List.of(new BigDecimal("0.80")));
    var frechal = resultado.frechais().getFirst();

    assertThat(frechal.parcelasCarga())
        .extracting(CalculadoraVigaMadeira.ParcelaCarga::natureza)
        .containsExactly("PERMANENTE", "VARIAVEL", "PERMANENTE");
    assertThat(
            frechal.momentoPermanenteCaracteristico().add(frechal.momentoVariavelCaracteristico()))
        .isEqualByComparingTo(frechal.momentoFletorMaximo());
    assertThat(frechal.resistenciaFlexao().estado()).isEqualTo("CALCULADO_COMPARAVEL");
    assertThat(resultado.limitesCargaPilares())
        .allSatisfy(
            limite -> {
              assertThat(limite.estado()).isEqualTo("CALCULADO_COMPARAVEL");
              assertThat(limite.cargaSolicitanteKN()).isPositive();
              assertThat(limite.limiteResistenteKN()).isPositive();
            });
    // Oráculo independente: q_viga = 0,06 x 0,16 x 5,3955 = 0,0517968 kN/m.
    // Baldrame: q_G = q_viga + 2/4 = 0,5517968; R_G = q_G x 4/2 = 1,1035936 kN.
    // Frechal: q_G = q_viga + 1,20/4 = 0,3517968; R_G = 0,7035936 kN.
    // Piso variável: q_Q = 0,80/4 = 0,20; R_Q = 0,40 kN. Pilar próprio = 3 x 0,12² x 5,3955.
    assertThat(resultado.baldrames().getFirst().reacaoPermanenteCaracteristica())
        .isEqualByComparingTo("1.1035936000");
    assertThat(frechal.reacaoPermanenteCaracteristica()).isEqualByComparingTo("0.7035936000");
    assertThat(frechal.reacaoVariavelCaracteristica()).isEqualByComparingTo("0.4000000000");
    assertThat(resultado.limitesCargaPilares().getFirst().cargaSolicitanteKN())
        .as("a reação qL/2 já representa o apoio e não pode ser dividida novamente")
        .isEqualByComparingTo("3.21235464000");
    assertThat(resultado.limitesCargaPilares().getLast().cargaSolicitanteKN())
        .isEqualByComparingTo("3.21235464000");
  }

  @Test
  void deveSomarParcelasIndependentesNosPilaresExtremosEIntermediarioEmDoisPaineis() {
    var parametros =
        new InventarioEstruturaMadeira.Parametros(
            new BigDecimal("0.06"),
            new BigDecimal("0.16"),
            new BigDecimal("0.12"),
            new BigDecimal("0.12"),
            new BigDecimal("5.3955"));
    var inventario =
        InventarioEstruturaMadeira.calcular(
            new BigDecimal("4"), new BigDecimal("3"), 2, parametros);
    var resultado =
        new CalculadoraEstruturaMadeira()
            .calcular(
                inventario,
                List.of(new BigDecimal("2"), new BigDecimal("2")),
                List.of(new BigDecimal("1.20"), new BigDecimal("1.20")),
                List.of(new BigDecimal("0.80"), new BigDecimal("0.80")));

    // Cada painel tem L=2 m. q_G do baldrame = 0,0517968 + 2/2;
    // q_G do frechal = 0,0517968 + 1,20/2; q_Q do frechal = 0,80/2.
    assertThat(resultado.baldrames())
        .allSatisfy(
            viga ->
                assertThat(viga.reacaoPermanenteCaracteristica())
                    .isEqualByComparingTo("1.0517968000"));
    assertThat(resultado.frechais())
        .allSatisfy(
            viga -> {
              assertThat(viga.reacaoPermanenteCaracteristica())
                  .isEqualByComparingTo("0.6517968000");
              assertThat(viga.reacaoVariavelCaracteristica()).isEqualByComparingTo("0.4000000000");
            });
    assertThat(resultado.cargasAxiaisPilares())
        .containsExactly(
            new BigDecimal("2.3366792000"),
            new BigDecimal("4.4402728000"),
            new BigDecimal("2.3366792000"));
    assertThat(resultado.limitesCargaPilares())
        .extracting(
            io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga
                ::cargaSolicitanteKN)
        .containsExactly(
            new BigDecimal("3.07768296000"),
            new BigDecimal("5.85235464000"),
            new BigDecimal("3.07768296000"));
  }
}
