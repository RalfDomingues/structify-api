package io.github.ralfdomingues.structify.service.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.dominio.estimativa.TotalMaterial;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ConsolidacaoMateriaisIntegradaTest {
  private final AnaliseGeometricaService service = new AnaliseGeometricaService();

  @Test
  void deveDescontarPecasDaAlvenariaESomarParcelasSemDuplicar() {
    var resultado =
        service.analisar(
            bd("8"),
            bd("2.8"),
            bd("0.09"),
            "BLOCO_CERAMICO",
            List.of(
                new Abertura(TipoAbertura.JANELA, bd("1.2"), bd("1.2"), 1, bd("1.8"), bd("0.8")),
                new Abertura(TipoAbertura.PORTA, bd("0.9"), bd("2.1"), 1, bd("4"), null),
                new Abertura(TipoAbertura.JANELA, bd("1.2"), bd("1.2"), 1, bd("6.2"), bd("0.8"))));

    assertThat(resultado.areaLiquida()).isEqualByComparingTo("17.63");
    assertThat(resultado.estimativaMaterial().memoriaCalculo())
        .contains("17.63 m²", "0.85 m²", "16.78 m²");
    var totais = resultado.consolidacaoMateriais().totais();
    assertThat(total(totais, "Blocos cerâmicos 9 x 19 x 19 cm").quantidade())
        .isEqualByComparingTo("476");
    assertThat(total(totais, "Argamassa de assentamento 1:2:8").quantidade())
        .isEqualByComparingTo("164.4");
    assertThat(total(totais, "Peça pré-moldada de concreto armado").quantidade())
        .isEqualByComparingTo("85");
    assertThat(total(totais, "Peça pré-moldada de concreto armado").unidade()).isEqualTo("L");
    assertThat(total(totais, "Argamassa de assentamento de peças 1:2:9").quantidade())
        .isEqualByComparingTo("11.05");
    assertThat(total(totais, "Peça pré-moldada de concreto armado").parcelas()).hasSize(5);
    assertThat(
            total(totais, "Peça pré-moldada de concreto armado").parcelas().stream()
                .map(parcela -> parcela.origem()))
        .containsExactly("Verga 1", "Contraverga 1", "Verga 2", "Verga 3", "Contraverga 3");
    assertThat(
            total(totais, "Argamassa de assentamento de peças 1:2:9")
                .parcelas()
                .getFirst()
                .politicaPerdas())
        .contains("não confirmada");
    assertThat(
            total(totais, "Argamassa de assentamento de peças 1:2:9")
                .parcelas()
                .get(1)
                .politicaPerdas())
        .contains("incorporada");
  }

  @ParameterizedTest
  @CsvSource({"0.09, 0.012, 1.56, 105037", "0.15, 0.018, 1.8, 105036", "0.20, 0.018, 1.8, 105036"})
  void deveUsarComposicaoControladaDaVergaParaCadaEspessura(
      String espessura, String peca, String argamassa, String codigo) {
    var resultado =
        service.analisar(
            bd("4"),
            bd("3"),
            bd(espessura),
            "BLOCO_CERAMICO",
            List.of(new Abertura(TipoAbertura.PORTA, bd("0.8"), bd("2.1"), 1, bd("2"), null)));
    var totais = resultado.consolidacaoMateriais().totais();
    assertThat(total(totais, "Peça pré-moldada de concreto armado").quantidade())
        .isEqualByComparingTo(bd(peca).multiply(bd("1000")));
    assertThat(total(totais, "Argamassa de assentamento de peças 1:2:9").quantidade())
        .isEqualByComparingTo(argamassa);
    assertThat(total(totais, "Peça pré-moldada de concreto armado").parcelas().getFirst().fonte())
        .contains(codigo);
  }

  @Test
  void deveComporConcretoC25DeVigaPilarELajeComPerdasDoSinapi() {
    var entrada =
        new EntradaViga(bd("0.12"), bd("25"), null, bd("10"), bd("0.12"), null, null, null, null);
    var resultado =
        service.analisar(
            bd("4"),
            bd("3"),
            bd("0.09"),
            "BLOCO_CERAMICO",
            List.of(),
            entrada,
            new EntradaPilar(bd("3"), "EXTREMIDADE", bd("0.19")));
    var concreto =
        total(resultado.consolidacaoMateriais().totais(), "Concreto usinado bombeável C25");
    assertThat(concreto.parcelas()).anyMatch(parcela -> parcela.origem().startsWith("Viga"));
    assertThat(concreto.parcelas()).anyMatch(parcela -> parcela.origem().startsWith("Pilar"));
    assertThat(concreto.parcelas()).anyMatch(parcela -> parcela.origem().startsWith("Laje"));
    assertThat(concreto.unidade()).isEqualTo("L");
    assertThat(concreto.parcelas())
        .allSatisfy(
            parcela ->
                assertThat(parcela.memoriaCalculo()).contains("m³", "1,103 m³/m³", "1000 L/m³"));
    assertThat(concreto.quantidade())
        .isEqualByComparingTo(
            concreto.parcelas().stream()
                .map(parcela -> parcela.quantidade())
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    assertThat(concreto.parcelas())
        .allSatisfy(
            parcela -> assertThat(parcela.politicaPerdas()).contains("10,3%", "sem acréscimo"));
    assertThat(resultado.consolidacaoMateriais().volumesSemComposicao()).isEmpty();
  }

  @Test
  void deveConsolidarTabuasDeMadeiraDiretamenteEmUnidades() {
    var resultado = service.analisar(bd("4"), bd("3"), bd("0.10"), "TABUA_E_MATA_JUNTA", List.of());
    assertThat(resultado.consolidacaoMateriais().totais())
        .anyMatch(
            total ->
                total.material().equals("Tábuas verticais de fechamento")
                    && total.unidade().equals("un")
                    && total.quantidade().stripTrailingZeros().toPlainString().equals("14"));
    assertThat(resultado.estimativaMaterial().componentes())
        .noneMatch(componente -> componente.componente().equals("Tábuas equivalentes de 30 cm"));
    assertThat(resultado.consolidacaoMateriais().volumesSemComposicao()).isEmpty();
  }

  private TotalMaterial total(List<TotalMaterial> totais, String nome) {
    return totais.stream().filter(total -> total.material().equals(nome)).findFirst().orElseThrow();
  }

  private BigDecimal bd(String valor) {
    return new BigDecimal(valor);
  }
}
