package io.github.ralfdomingues.structify.service.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.data.Offset.offset;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.dominio.avaliacao.EstadoAvaliacao;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CenariosIntegradosEstruturaCompletaTest {

  private final AnaliseGeometricaService service = new AnaliseGeometricaService();

  @Test
  void deveAdotarDimensaoPadraoDoPilarEmTodaAGeometria() {
    var resultado =
        service.analisar(
            bd("8"),
            bd("3"),
            bd("0.09"),
            "BLOCO_CERAMICO",
            List.of(),
            new EntradaViga(bd("0.12"), bd("25"), null, null, null),
            new EntradaPilar(bd("3"), null, null));

    assertThat(resultado.distribuicaoEstrutural().pilares())
        .hasSize(3)
        .allSatisfy(
            pilar -> {
              assertThat(pilar.dimensaoLongitudinal()).isEqualByComparingTo("0.19");
              assertThat(pilar.fimHorizontal().subtract(pilar.inicioHorizontal()))
                  .isEqualByComparingTo("0.19");
              assertThat(pilar.resultadoPilar().menorDimensao()).isEqualByComparingTo("0.19");
            });
  }

  @Test
  void deveConservarAreaDaLajeEParcelaPermanenteEmPaineisComDivisaoNaoExata() {
    var resultado =
        service.analisar(
            bd("80"),
            bd("3"),
            bd("0.09"),
            "BLOCO_CERAMICO",
            List.of(),
            new EntradaViga(bd("0.12"), bd("25"), bd("4"), bd("240"), null, null, null, null, null),
            new EntradaPilar(bd("3"), null, bd("0.19")));

    BigDecimal cargaPermanenteLaje =
        resultado.distribuicaoEstrutural().paineis().stream()
            .map(
                painel ->
                    painel.resultadoViga().parcelasCarga().stream()
                        .filter(
                            parcela ->
                                parcela.codigo().equals("LAJE_PERMANENTE_ADICIONAL")
                                    || parcela.codigo().equals("LAJE_PESO_PROPRIO"))
                        .findFirst()
                        .orElseThrow()
                        .valor()
                        .multiply(painel.comprimento()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    assertThat(cargaPermanenteLaje).isCloseTo(bd("960"), offset(bd("0.000001")));
  }

  @Test
  void naoDeveSomarReacoesLocaisDasVergasNovamenteNaVigaGlobal() {
    EntradaViga viga = new EntradaViga(bd("0.12"), bd("25"), null, null, null);
    var semAbertura =
        service.analisar(bd("6"), bd("3"), bd("0.09"), "BLOCO_CERAMICO", List.of(), viga);
    var comAbertura =
        service.analisar(
            bd("6"),
            bd("3"),
            bd("0.09"),
            "BLOCO_CERAMICO",
            List.of(janela("1.20", "1.00", "3", "0.90")),
            viga);

    assertThat(comAbertura.elementosVao().getFirst().solicitacao().cargaCaracteristicaTotal())
        .isPositive();
    assertThat(
            comAbertura
                .distribuicaoEstrutural()
                .paineis()
                .getFirst()
                .resultadoViga()
                .cargaCaracteristicaTotal())
        .isEqualByComparingTo(
            semAbertura
                .distribuicaoEstrutural()
                .paineis()
                .getFirst()
                .resultadoViga()
                .cargaCaracteristicaTotal()
                .subtract(
                    bd("0.7")
                        .multiply(bd("1.2"))
                        .divide(bd("6"), 8, java.math.RoundingMode.HALF_UP)));
  }

  @Test
  void deveManterInvariantesNaParedeDeOitentaMetrosComEstruturaCompletaEAberturas() {
    List<Abertura> aberturas =
        List.of(
            porta("0.90", "2.10", "2.00"),
            janela("1.20", "1.00", "10.10", "0.90"),
            janela("1.20", "1.00", "20.00", "0.90"));

    ResultadoAnaliseGeometrica resultado =
        service.analisar(
            bd("80.00"),
            bd("3.00"),
            bd("0.09"),
            "BLOCO_CERAMICO",
            aberturas,
            new EntradaViga(
                bd("0.12"),
                bd("25"),
                bd("4.00"),
                bd("240.00"),
                bd("0.12"),
                "RESIDENCIAL_GERAL",
                null,
                bd("1.00"),
                "PERMANENTE"),
            new EntradaPilar(bd("3.00"), "EXTREMIDADE", bd("0.19")));

    var distribuicao = resultado.distribuicaoEstrutural();
    assertThat(distribuicao.quantidadePaineis()).isEqualTo(18);
    assertThat(distribuicao.quantidadePilares()).isEqualTo(19);
    assertThat(distribuicao.paineis())
        .allSatisfy(
            painel -> {
              assertThat(painel.comprimento()).isBetween(bd("3.00"), bd("7.00"));
              assertThat(painel.resultadoViga()).isNotNull();
              assertThat(
                      painel
                          .resultadoViga()
                          .reacaoApoioA()
                          .add(painel.resultadoViga().reacaoApoioB()))
                  .isCloseTo(
                      painel
                          .resultadoViga()
                          .cargaCaracteristicaTotal()
                          .multiply(painel.comprimento()),
                      offset(bd("0.000001")));
            });
    assertThat(distribuicao.pilares())
        .allSatisfy(pilar -> assertThat(pilar.resultadoPilar()).isNotNull());
    assertThat(resultado.areaBruta())
        .isEqualByComparingTo(resultado.areaLiquida().add(resultado.areaAberturas()));
    assertThat(resultado.elementosVao())
        .hasSize(5)
        .allMatch(elemento -> elemento.aplicavel() && elemento.cabeNaParede());
    assertThat(resultado.avaliacaoConfiguracao().estado())
        .isEqualTo(EstadoAvaliacao.CONFIGURACAO_INADEQUADA);
    assertThat(resultado.avaliacaoConfiguracao().impedimentos())
        .isNotEmpty()
        .allMatch(impedimento -> impedimento.contains("não atende:"));
  }

  @Test
  void deveConservarReacoesAoAgrupaLasNosPilares() {
    ResultadoAnaliseGeometrica resultado =
        service.analisar(
            bd("80.00"),
            bd("3.00"),
            bd("0.09"),
            "BLOCO_CERAMICO",
            List.of(),
            new EntradaViga(
                bd("0.12"), bd("25"), null, null, null, null, null, null, bd("0.60"), "VARIAVEL"),
            new EntradaPilar(bd("3.00"), "EXTREMIDADE", bd("0.19")));

    BigDecimal somaReacoesVigas =
        resultado.distribuicaoEstrutural().paineis().stream()
            .map(
                painel ->
                    painel.resultadoViga().parcelasCarga().stream()
                        .map(parcela -> parcela.valor().multiply(painel.comprimento()))
                        .reduce(BigDecimal.ZERO, BigDecimal::add))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal somaRecebidaPilares =
        resultado.distribuicaoEstrutural().pilares().stream()
            .flatMap(pilar -> pilar.resultadoPilar().parcelasSolicitacao().stream())
            .filter(parcela -> !parcela.codigo().equals("PESO_PROPRIO_PILAR"))
            .map(parcela -> parcela.valorCaracteristico())
            .reduce(BigDecimal.ZERO, BigDecimal::add);

    assertThat(somaRecebidaPilares).isCloseTo(somaReacoesVigas, offset(bd("0.000001")));

    for (var pilar : resultado.distribuicaoEstrutural().pilares()) {
      var paineisConectados =
          pilar.paineisConectados().stream()
              .map(indice -> resultado.distribuicaoEstrutural().paineis().get(indice - 1))
              .toList();
      var parcelasRecebidas =
          pilar.resultadoPilar().parcelasSolicitacao().stream()
              .filter(parcela -> !parcela.codigo().equals("PESO_PROPRIO_PILAR"))
              .toList();
      assertThat(parcelasRecebidas)
          .hasSize(
              paineisConectados.stream()
                  .mapToInt(painel -> painel.resultadoViga().parcelasCarga().size())
                  .sum());

      for (int indicePainel = 0; indicePainel < paineisConectados.size(); indicePainel++) {
        var painel = paineisConectados.get(indicePainel);
        String sufixo = paineisConectados.size() == 1 ? "" : "_VIGA_" + (indicePainel + 1);
        for (var parcelaViga : painel.resultadoViga().parcelasCarga()) {
          var parcelaPilar =
              parcelasRecebidas.stream()
                  .filter(parcela -> parcela.codigo().equals(parcelaViga.codigo() + sufixo))
                  .findFirst()
                  .orElseThrow(
                      () ->
                          new AssertionError(
                              "Parcela esperada "
                                  + parcelaViga.codigo()
                                  + sufixo
                                  + "; recebidas: "
                                  + parcelasRecebidas.stream()
                                      .map(parcela -> parcela.codigo())
                                      .toList()));
          BigDecimal reacaoEsperada =
              parcelaViga
                  .valor()
                  .multiply(painel.resultadoViga().vao())
                  .divide(bd("2"), 8, java.math.RoundingMode.HALF_UP);
          assertThat(parcelaPilar.valorCaracteristico()).isEqualByComparingTo(reacaoEsperada);
          String naturezaEsperada =
              parcelaViga.natureza() == null
                      || parcelaViga.natureza().isBlank()
                      || "NAO_INFORMADA".equals(parcelaViga.natureza())
                  ? "PERMANENTE"
                  : parcelaViga.natureza();
          assertThat(parcelaPilar.naturezaConsiderada()).isEqualTo(naturezaEsperada);
        }
      }
    }
  }

  @Test
  void deveRecusarEstruturaDeConcretoParaParedeDeMadeira() {
    assertThatThrownBy(
            () ->
                service.analisar(
                    bd("12.00"),
                    bd("3.00"),
                    bd("0.10"),
                    "TABUA_E_MATA_JUNTA",
                    List.of(janela("1.20", "1.00", "2.00", "0.90")),
                    new EntradaViga(bd("0.12"), bd("25"), null, null, null),
                    new EntradaPilar(bd("3.00"), "EXTREMIDADE", bd("0.19"))))
        .isInstanceOf(
            io.github.ralfdomingues.structify.dominio.analisegeometrica
                .AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("não pode ser combinada com estrutura de concreto");
  }

  @Test
  void deveDistinguirAberturaLivreDeElementoLocalQueCruzaApoio() {
    ResultadoAnaliseGeometrica resultado =
        service.analisar(
            bd("8.00"),
            bd("3.00"),
            bd("0.09"),
            "BLOCO_CERAMICO",
            List.of(janela("1.20", "1.00", "3.30", "0.90")),
            new EntradaViga(bd("0.12"), bd("25"), null, null, null),
            new EntradaPilar(bd("3.00"), "EXTREMIDADE", bd("0.19")));

    assertThat(resultado.avaliacaoConfiguracao().impedimentos())
        .noneMatch(motivo -> motivo.startsWith("Janela 1 atravessa"))
        .anyMatch(
            motivo -> motivo.startsWith("Contraverga da abertura 1") && motivo.contains("apoio"));
    assertThat(resultado.avaliacaoConfiguracao().estado())
        .isEqualTo(EstadoAvaliacao.CONFIGURACAO_INADEQUADA);
  }

  @Test
  void deveRejeitarContravergaQueAtravesseOutraAberturaMesmoComFolgaEntreOsVaos() {
    List<Abertura> aberturas =
        List.of(porta("0.90", "2.10", "3.00"), janela("1.20", "1.00", "4.10", "0.90"));

    ResultadoAnaliseGeometrica resultado =
        service.analisar(bd("8.00"), bd("3.00"), bd("0.09"), "BLOCO_CERAMICO", aberturas);

    assertThat(resultado.avaliacaoConfiguracao().estado())
        .isEqualTo(EstadoAvaliacao.CONFIGURACAO_INADEQUADA);
    assertThat(resultado.avaliacaoConfiguracao().impedimentos())
        .anyMatch(motivo -> motivo.startsWith("Contraverga da abertura 2 atravessa a abertura 1"));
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
