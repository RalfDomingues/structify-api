package io.github.ralfdomingues.structify.dominio.madeira;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class AnaliseCasaAraucariaTest {
  private final AnaliseCasaAraucaria analise = new AnaliseCasaAraucaria();
  private final Parede parede =
      new Parede(new BigDecimal("8.00"), new BigDecimal("3.00"), new BigDecimal("0.10"));

  @Test
  void deveReposicionarEsteiosNosEncontrosInformados() {
    var longa = new Parede(new BigDecimal("16"), new BigDecimal("2.8"), new BigDecimal("0.10"));
    var resultado =
        analise.calcular(
            longa,
            List.of(),
            new BigDecimal("0.25"),
            true,
            null,
            null,
            null,
            List.of(new BigDecimal("5"), new BigDecimal("10.5")));
    assertThat(resultado.paineis()).hasSize(3);
    assertThat(
            resultado.inventarioEstrutura().pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.PILAR))
        .hasSize(4);
    assertThat(resultado.paineis())
        .extracting(ResultadoCasaAraucaria.Painel::fim)
        .containsExactly(new BigDecimal("5"), new BigDecimal("10.5"), new BigDecimal("16"));
  }

  @Test
  void deveAtenderFrechaisDaParedeQuatroNoExemploV26() {
    var paredeExemplo =
        new Parede(new BigDecimal("8"), new BigDecimal("2.8"), new BigDecimal("0.10"));
    var portas =
        List.of(
            new Abertura(
                TipoAbertura.PORTA,
                new BigDecimal("0.8"),
                new BigDecimal("2.1"),
                1,
                new BigDecimal("1.3"),
                BigDecimal.ZERO),
            new Abertura(
                TipoAbertura.PORTA,
                new BigDecimal("0.8"),
                new BigDecimal("2.1"),
                1,
                new BigDecimal("5"),
                BigDecimal.ZERO),
            new Abertura(
                TipoAbertura.PORTA,
                new BigDecimal("0.8"),
                new BigDecimal("2.1"),
                1,
                new BigDecimal("7"),
                BigDecimal.ZERO));
    var referencia =
        analise.calcular(
            paredeExemplo,
            List.of(),
            new BigDecimal("0.25"),
            true,
            new AnaliseCasaAraucaria.EntradaPiso(
                new BigDecimal("6"), new BigDecimal("0.025"), "RESIDENCIAL_GERAL", null));
    var piso = referencia.pisoSuperior();
    BigDecimal areaTributaria = new BigDecimal("13.25");
    BigDecimal permanente =
        piso.pesoAssoalhoPorArea()
            .multiply(piso.area())
            .add(piso.pesoBarrotesTotal())
            .multiply(areaTributaria)
            .divide(piso.area());
    BigDecimal variavel = piso.sobrecargaUsoPorArea().multiply(areaTributaria);
    var resultado =
        analise.calcular(
            paredeExemplo,
            portas,
            new BigDecimal("0.25"),
            true,
            null,
            permanente,
            variavel,
            List.of(new BigDecimal("4"), new BigDecimal("6")));
    assertThat(resultado.solicitacoes().frechais())
        .hasSize(3)
        .allSatisfy(frechal -> assertThat(frechal.resistenciaFlexao().secaoAtende()).isTrue());
  }

  @Test
  void deveTransferirParcelaDoPisoCompartilhadoAosFrechaisEEsteios() {
    var semPiso = analise.calcular(parede, List.of(), new BigDecimal("0.19"));
    var comParcela =
        analise.calcular(
            parede,
            List.of(),
            new BigDecimal("0.19"),
            true,
            null,
            new BigDecimal("12"),
            new BigDecimal("18"));
    assertThat(comParcela.pisoSuperior()).isNull();
    assertThat(comParcela.solicitacoes().frechais())
        .allSatisfy(
            frechal ->
                assertThat(frechal.parcelasCarga())
                    .extracting(CalculadoraVigaMadeira.ParcelaCarga::codigo)
                    .contains("PISO_SUPERIOR_G", "PISO_SUPERIOR_Q"));
    assertThat(comParcela.solicitacoes().frechais())
        .allSatisfy(
            frechal -> {
              assertThat(frechal.parcelasCarga())
                  .filteredOn(parcela -> parcela.codigo().equals("PISO_SUPERIOR_G"))
                  .singleElement()
                  .extracting(CalculadoraVigaMadeira.ParcelaCarga::valorLinear)
                  .isEqualTo(new BigDecimal("1.500000000000"));
              assertThat(frechal.parcelasCarga())
                  .filteredOn(parcela -> parcela.codigo().equals("PISO_SUPERIOR_Q"))
                  .singleElement()
                  .extracting(CalculadoraVigaMadeira.ParcelaCarga::valorLinear)
                  .isEqualTo(new BigDecimal("2.250000000000"));
            });
    BigDecimal cargaAnterior =
        semPiso.solicitacoes().cargasAxiaisPilares().stream()
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal cargaNova =
        comParcela.solicitacoes().cargasAxiaisPilares().stream()
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    assertThat(cargaNova.subtract(cargaAnterior)).isEqualByComparingTo("30");
  }

  @Test
  void deveAumentarAutomaticamenteLarguraDosFrechaisReprovadosPeloPiso() {
    var paredeExemplo =
        new Parede(new BigDecimal("8"), new BigDecimal("2.8"), new BigDecimal("0.10"));
    var resultado =
        analise.calcular(
            paredeExemplo,
            List.of(),
            new BigDecimal("0.19"),
            true,
            new AnaliseCasaAraucaria.EntradaPiso(
                new BigDecimal("6"), new BigDecimal("0.025"), "RESIDENCIAL_GERAL", null));

    assertThat(resultado.solicitacoes().frechais())
        .hasSize(2)
        .allSatisfy(
            frechal -> {
              assertThat(frechal.largura()).isGreaterThan(new BigDecimal("0.10"));
              assertThat(frechal.largura()).isLessThanOrEqualTo(new BigDecimal("0.30"));
              assertThat(frechal.resistenciaFlexao().secaoAtende()).isTrue();
            });
    assertThat(
            resultado
                .inventarioEstrutura()
                .pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.FRECHAL))
        .extracting(InventarioEstruturaMadeira.Peca::larguraSecao)
        .containsExactlyElementsOf(
            resultado.solicitacoes().frechais().stream()
                .map(CalculadoraVigaMadeira.Resultado::largura)
                .toList());
    assertThat(resultado.hipotese()).contains("ajustados individualmente");
  }

  @Test
  void deveAumentarAlturaDoFrechalQuandoLarguraMaximaNaoSuportaPisoCompartilhado() {
    var paredeSeisMetros =
        new Parede(new BigDecimal("6"), new BigDecimal("2.8"), new BigDecimal("0.10"));
    var resultado =
        analise.calcular(
            paredeSeisMetros,
            List.of(
                new Abertura(
                    TipoAbertura.PORTA,
                    new BigDecimal("0.8"),
                    new BigDecimal("2.25"),
                    1,
                    new BigDecimal("1.5"),
                    BigDecimal.ZERO)),
            new BigDecimal("0.25"),
            false,
            null,
            new BigDecimal("5"),
            new BigDecimal("43"));

    var frechal = resultado.solicitacoes().frechais().getFirst();
    var peca =
        resultado
            .inventarioEstrutura()
            .pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.FRECHAL)
            .getFirst();
    assertThat(frechal.largura()).isEqualByComparingTo("0.30");
    assertThat(frechal.altura()).isGreaterThan(new BigDecimal("0.38"));
    assertThat(frechal.altura()).isLessThanOrEqualTo(new BigDecimal("0.55"));
    assertThat(frechal.resistenciaFlexao().secaoAtende()).isTrue();
    assertThat(peca.alturaOuProfundidadeSecao()).isEqualByComparingTo(frechal.altura());
    assertThat(peca.volume())
        .isEqualByComparingTo(
            peca.comprimento()
                .multiply(peca.larguraSecao())
                .multiply(peca.alturaOuProfundidadeSecao()));
  }

  @Test
  void deveContinuarAumentandoLarguraAlemDeTrintaCentimetrosSeNecessario() {
    var paredeSeisMetros =
        new Parede(new BigDecimal("6"), new BigDecimal("2.8"), new BigDecimal("0.10"));
    var resultado =
        analise.calcular(
            paredeSeisMetros,
            List.of(),
            new BigDecimal("0.25"),
            false,
            null,
            BigDecimal.ZERO,
            new BigDecimal("200"));

    var frechal = resultado.solicitacoes().frechais().getFirst();
    assertThat(frechal.altura()).isGreaterThan(new BigDecimal("0.60"));
    assertThat(frechal.resistenciaFlexao().secaoAtende()).isTrue();
  }

  @Test
  void deveDimensionarCadaEsteioPelaCargaAxialQueRecebe() {
    var resultado =
        analise.calcular(
            parede, List.of(), null, true, null, new BigDecimal("300"), BigDecimal.ZERO);
    var pilares =
        resultado.inventarioEstrutura().pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.PILAR);

    assertThat(pilares).hasSize(3);
    assertThat(pilares.get(1).larguraSecao()).isGreaterThan(pilares.get(0).larguraSecao());
    assertThat(pilares.get(0).larguraSecao()).isEqualByComparingTo(pilares.get(2).larguraSecao());
    assertThat(pilares)
        .allSatisfy(
            pilar -> {
              assertThat(pilar.larguraSecao()).isGreaterThanOrEqualTo(new BigDecimal("0.10"));
              assertThat(pilar.larguraSecao()).isLessThanOrEqualTo(new BigDecimal("0.30"));
              assertThat(pilar.larguraSecao())
                  .isEqualByComparingTo(pilar.alturaOuProfundidadeSecao());
            });
    assertThat(resultado.solicitacoes().limitesCargaPilares())
        .allSatisfy(limite -> assertThat(limite.capacidadeSuficiente()).isTrue());
  }

  @Test
  void deveRejeitarParcelaCompartilhadaIncompletaOuDuplicadaPorPisoIndividual() {
    assertThatThrownBy(
            () ->
                analise.calcular(
                    parede,
                    List.of(),
                    new BigDecimal("0.19"),
                    true,
                    null,
                    new BigDecimal("12"),
                    null))
        .hasMessageContaining("Informe as duas parcelas não negativas");
    assertThatThrownBy(
            () ->
                analise.calcular(
                    parede,
                    List.of(),
                    new BigDecimal("0.19"),
                    true,
                    new AnaliseCasaAraucaria.EntradaPiso(
                        new BigDecimal("3"), new BigDecimal("0.025"), "RESIDENCIAL_GERAL", null),
                    new BigDecimal("12"),
                    new BigDecimal("18")))
        .hasMessageContaining("sem duplicar o piso individual");
  }

  @Test
  void deveConservarCargasDaVedacaoEDoPisoAteApoiosCorretos() {
    var resultado =
        analise.calcular(
            parede,
            List.of(),
            new BigDecimal("0.12"),
            new AnaliseCasaAraucaria.EntradaPiso(
                new BigDecimal("3.00"), new BigDecimal("0.025"), "RESIDENCIAL_GERAL", null));

    assertThat(resultado.paineis()).hasSize(2);
    assertThat(
            resultado
                .inventarioEstrutura()
                .pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.FRECHAL))
        .allSatisfy(
            frechal -> {
              assertThat(frechal.larguraSecao()).isEqualByComparingTo("0.10");
              assertThat(frechal.alturaOuProfundidadeSecao()).isEqualByComparingTo("0.38");
            });
    assertThat(resultado.hipotese()).contains("10 × 38 cm").doesNotContain("6 × 16 cm");
    assertThat(
            resultado.inventarioEstrutura().pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.PILAR))
        .hasSize(3);
    assertThat(resultado.pisoSuperior().barrotes()).hasSize(16);
    assertThat(resultado.pisoSuperior().barrotes())
        .allSatisfy(
            barrote -> {
              assertThat(barrote.solicitacao().largura()).isEqualByComparingTo("0.08");
              assertThat(barrote.solicitacao().altura()).isEqualByComparingTo("0.20");
              assertThat(barrote.solicitacao().resistenciaFlexao().secaoAtende()).isTrue();
            });
    assertThat(resultado.pisoSuperior().volumeBarrotes()).isEqualByComparingTo("0.768");
    assertThat(resultado.pisoSuperior().volumeAssoalho()).isEqualByComparingTo("0.600000");
    assertThat(resultado.pisoSuperior().volumeTotal()).isEqualByComparingTo("1.368000");
    assertThat(resultado.pisoSuperior().memoriaCalculo()).contains("altura inicial de 20 cm");
    assertThat(resultado.solicitacoes().frechais())
        .allSatisfy(frechal -> assertThat(frechal.resistenciaFlexao().secaoAtende()).isTrue());
    BigDecimal cargaBarrotes =
        resultado.pisoSuperior().barrotes().stream()
            .map(barrote -> barrote.solicitacao().cargaTotal())
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal cargaApoioExterno =
        resultado.pisoSuperior().barrotes().stream()
            .map(CalculadoraPisoMadeira.Barrote::reacaoApoioExterno)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal cargaNoFrechal =
        resultado.pisoSuperior().reacoesNoFrechalPorPainel().stream()
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    assertThat(cargaApoioExterno.add(cargaNoFrechal)).isEqualByComparingTo(cargaBarrotes);
    BigDecimal cargaPilares =
        resultado.solicitacoes().cargasAxiaisPilares().stream()
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal pesoVedacao =
        resultado.paineis().stream()
            .map(painel -> painel.vedacao().pesoProprio())
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    assertThat(cargaPilares)
        .isEqualByComparingTo(
            pesoVedacao
                .add(resultado.inventarioEstrutura().pesoProprioTotal())
                .add(cargaNoFrechal));
    assertThat(resultado.volumeTotalMadeira())
        .isEqualByComparingTo(
            resultado
                .volumeVedacao()
                .add(resultado.inventarioEstrutura().volumeTotal())
                .add(resultado.pisoSuperior().volumeTotal()));
  }

  @Test
  void deveImpedirAberturaSobreEsteioSemMoverOVao() {
    var abertura =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.00"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("4.00"),
            new BigDecimal("0.80"));
    assertThatThrownBy(() -> analise.calcular(parede, List.of(abertura), new BigDecimal("0.12")))
        .hasMessageContaining("atravessa pilar ou junta");
  }

  @Test
  void deveDistribuirEsteiosAdicionaisSemInventarCargaDePiso() {
    var paredeLonga =
        new Parede(new BigDecimal("20.00"), new BigDecimal("3.00"), new BigDecimal("0.10"));
    var janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.00"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("2.00"),
            new BigDecimal("1.00"));
    var resultado = analise.calcular(paredeLonga, List.of(janela), new BigDecimal("0.14"));

    assertThat(resultado.paineis()).hasSize(4);
    assertThat(
            resultado.inventarioEstrutura().pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.PILAR))
        .hasSize(5);
    assertThat(resultado.pisoSuperior()).isNull();
    assertThat(resultado.solicitacoes().frechais())
        .allSatisfy(
            frechal ->
                assertThat(frechal.parcelasCarga())
                    .extracting(CalculadoraVigaMadeira.ParcelaCarga::codigo)
                    .containsExactly("PESO_PROPRIO"));
    assertThat(resultado.paineis().getFirst().vedacao().areaTabuas())
        .isLessThan(resultado.paineis().get(1).vedacao().areaTabuas());
  }

  @Test
  void deveQuantificarPecasDiscretasPorPainelSemFracoes() {
    var janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.20"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("6.00"),
            new BigDecimal("0.80"));
    var resultado = analise.calcular(parede, List.of(janela), new BigDecimal("0.19"));

    assertThat(resultado.paineis())
        .allSatisfy(
            painel -> {
              assertThat(painel.vedacao().quantidadeTabuas()).isPositive();
              assertThat(painel.vedacao().quantidadeMataJuntas()).isPositive();
            });
    // A seção inicial automática é 10 cm: cada painel reserva 0,10 m no esteio externo e 0,05 m no
    // interno.
    // Áreas: (4 - 0,10 - 0,05) × 3 = 11,55 m²; o segundo perde mais 1,2 m² do vão.
    assertThat(resultado.paineis().get(0).vedacao().areaTabuas()).isEqualByComparingTo("11.55");
    assertThat(resultado.paineis().get(1).vedacao().areaTabuas()).isEqualByComparingTo("10.35");
    assertThat(resultado.paineis())
        .extracting(painel -> painel.vedacao().quantidadeTabuas())
        .containsExactly(13, 12);
    assertThat(resultado.paineis().stream().mapToInt(p -> p.vedacao().quantidadeTabuas()).sum())
        .isEqualTo(25);
  }
}
