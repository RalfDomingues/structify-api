package io.github.ralfdomingues.structify.service.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.dominio.material.MaterialNaoEncontradoException;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.regratecnica.NivelResultadoRegra;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class AnaliseGeometricaServiceTest {

  private final AnaliseGeometricaService analiseGeometricaService = new AnaliseGeometricaService();

  @Test
  void deveAnalisarGeometriaDaParede() {
    ResultadoAnaliseGeometrica resultado =
        analiseGeometricaService.analisar(
            new BigDecimal("4.00"),
            new BigDecimal("3.00"),
            new BigDecimal("0.09"),
            "BLOCO_CERAMICO");

    assertThat(resultado.area()).isEqualByComparingTo("12.00");
    assertThat(resultado.volume()).isEqualByComparingTo("1.08");
    assertThat(resultado.areaBruta()).isEqualByComparingTo("12.00");
    assertThat(resultado.areaAberturas()).isEqualByComparingTo("0.00");
    assertThat(resultado.areaLiquida()).isEqualByComparingTo("12.00");
    assertThat(resultado.estimativaMaterial().quantidade()).isEqualByComparingTo("336");
    assertThat(resultado.estimativaMaterial().componentes()).hasSize(2);
    assertThat(resultado.estimativaMaterial().componentes().get(1).quantidade())
        .isEqualByComparingTo("117.6");
    assertThat(resultado.estimativaMaterial().componentes().get(1).unidade()).isEqualTo("L");
    assertThat(resultado.resultadosRegrasTecnicas())
        .filteredOn(regra -> regra.codigoRegra().equals("CARGA_LINEAR_PAREDE_001"))
        .singleElement()
        .satisfies(
            regra -> {
              assertThat(regra.codigoRegra()).isEqualTo("CARGA_LINEAR_PAREDE_001");
              assertThat(regra.aplicavel()).isTrue();
              assertThat(regra.valor()).isEqualByComparingTo("2.10");
            });
    assertThat(resultado.avaliacaoConfiguracao().estado().name())
        .isEqualTo("CONFIGURACAO_COM_RESSALVAS");
    assertThat(resultado.avaliacaoConfiguracao().ressalvas())
        .contains("A análise não inclui vigas e pilares pré-dimensionados.");
  }

  @Test
  void deveInformarQuandoCargaLinearNaoCobrirOBlocoControladoDeNoveCentimetros() {
    ResultadoAnaliseGeometrica resultado =
        analiseGeometricaService.analisar(
            new BigDecimal("4.00"),
            new BigDecimal("2.80"),
            new BigDecimal("0.09"),
            "BLOCO_CERAMICO");

    assertThat(resultado.resultadosRegrasTecnicas())
        .filteredOn(regra -> regra.codigoRegra().equals("CARGA_LINEAR_PAREDE_001"))
        .singleElement()
        .satisfies(
            regra -> {
              assertThat(regra.aplicavel()).isTrue();
              assertThat(regra.nivel()).isEqualTo(NivelResultadoRegra.INFORMACAO);
              assertThat(regra.valor()).isEqualByComparingTo("1.96");
              assertThat(regra.mensagem()).contains("NBR 6120");
            });
  }

  @Test
  void deveSelecionarComposicaoSinapiParaEspessuraInformada() {
    ResultadoAnaliseGeometrica resultado =
        analiseGeometricaService.analisar(
            new BigDecimal("8.00"),
            new BigDecimal("2.80"),
            new BigDecimal("0.14"),
            "BLOCO_CERAMICO");

    assertThat(resultado.areaLiquida()).isEqualByComparingTo("22.40");
    assertThat(resultado.volume()).isEqualByComparingTo("3.1360");
    assertThat(resultado.estimativaMaterial().aplicavel()).isTrue();
    assertThat(resultado.estimativaMaterial().quantidade()).isPositive();
    assertThat(resultado.estimativaMaterial().aviso()).isBlank();
    assertThat(resultado.estimativaMaterial().memoriaCalculo())
        .contains("referência de quantitativo 14 cm");
    assertThat(resultado.resultadosRegrasTecnicas())
        .filteredOn(regra -> regra.codigoRegra().equals("CARGA_LINEAR_PAREDE_001"))
        .singleElement()
        .satisfies(
            regra -> {
              assertThat(regra.aplicavel()).isTrue();
              assertThat(regra.valor()).isEqualByComparingTo("3.08");
            });
  }

  @Test
  void deveDescontarAberturasDaAreaLiquidaEDaEstimativa() {
    ResultadoAnaliseGeometrica resultado =
        analiseGeometricaService.analisar(
            new BigDecimal("4.00"),
            new BigDecimal("3.00"),
            new BigDecimal("0.09"),
            "BLOCO_CERAMICO",
            List.of(
                new Abertura(TipoAbertura.PORTA, new BigDecimal("0.80"), new BigDecimal("2.10"), 1),
                new Abertura(
                    TipoAbertura.JANELA, new BigDecimal("1.20"), new BigDecimal("1.00"), 2)));

    assertThat(resultado.areaBruta()).isEqualByComparingTo("12.00");
    assertThat(resultado.areaPortas()).isEqualByComparingTo("1.6800");
    assertThat(resultado.areaJanelas()).isEqualByComparingTo("2.4000");
    assertThat(resultado.areaAberturas()).isEqualByComparingTo("4.0800");
    assertThat(resultado.areaLiquida()).isEqualByComparingTo("7.9200");
    assertThat(resultado.volume()).isEqualByComparingTo("0.712800");
    assertThat(resultado.estimativaMaterial().quantidade()).isEqualByComparingTo("225");
    assertThat(resultado.estimativaMaterial().componentes().get(1).quantidade())
        .isEqualByComparingTo("77.6");
    assertThat(resultado.memoriaCalculoAberturas())
        .contains("área líquida = área bruta - área total de aberturas");
  }

  @Test
  void deveLancarExcecaoQuandoMaterialNaoExistir() {
    assertThatThrownBy(
            () ->
                analiseGeometricaService.analisar(
                    new BigDecimal("4.00"),
                    new BigDecimal("3.00"),
                    new BigDecimal("0.15"),
                    "MATERIAL_INVALIDO"))
        .isInstanceOf(MaterialNaoEncontradoException.class)
        .hasMessage("Material não encontrado: MATERIAL_INVALIDO");
  }

  @Test
  void deveLancarExcecaoQuandoAberturaForMaiorQueParede() {
    assertThatThrownBy(
            () ->
                analiseGeometricaService.analisar(
                    new BigDecimal("2.00"),
                    new BigDecimal("2.00"),
                    new BigDecimal("0.15"),
                    "BLOCO_CERAMICO",
                    List.of(
                        new Abertura(
                            TipoAbertura.PORTA,
                            new BigDecimal("3.00"),
                            new BigDecimal("2.00"),
                            1))))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("A largura de uma abertura não pode ser maior que o comprimento da parede");
  }

  @Test
  void deveAnalisarParedeDeTabuasEMataJuntasComAbertura() {
    ResultadoAnaliseGeometrica resultado =
        analiseGeometricaService.analisar(
            new BigDecimal("4.00"),
            new BigDecimal("3.00"),
            new BigDecimal("0.10"),
            "TABUA_E_MATA_JUNTA",
            List.of(
                new Abertura(
                    TipoAbertura.PORTA, new BigDecimal("1.00"), new BigDecimal("2.00"), 1)));

    assertThat(resultado.areaLiquida()).isEqualByComparingTo("10.0000");
    assertThat(resultado.estimativaMaterial().quantidade()).isEqualByComparingTo("12");
    assertThat(resultado.estimativaMaterial().unidade()).isEqualTo("un");
    assertThat(resultado.estimativaMaterial().componentes()).hasSize(2);
    assertThat(resultado.estimativaMaterial().componentes())
        .anySatisfy(
            componente -> {
              assertThat(componente.componente()).isEqualTo("Mata-juntas nas duas faces");
              assertThat(componente.quantidade()).isEqualByComparingTo("26");
              assertThat(componente.memoriaCalculo()).contains("66.00 m instalados");
            });
    assertThat(resultado.resultadosRegrasTecnicas())
        .filteredOn(regra -> regra.codigoRegra().equals("CARGA_LINEAR_MADEIRA_001"))
        .singleElement()
        .satisfies(
            regra -> {
              assertThat(regra.codigoRegra()).isEqualTo("CARGA_LINEAR_MADEIRA_001");
              assertThat(regra.aplicavel()).isTrue();
              assertThat(regra.valor().setScale(2, java.math.RoundingMode.HALF_UP))
                  .isEqualByComparingTo("0.40");
            });
  }

  @Test
  void deveRecusarVedacaoDeMadeiraComVigaEPilarDeConcreto() {
    Abertura janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.20"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("5.00"),
            new BigDecimal("1.00"));
    assertThatThrownBy(
            () ->
                analiseGeometricaService.analisar(
                    new BigDecimal("8.00"),
                    new BigDecimal("3.00"),
                    new BigDecimal("0.10"),
                    "TABUA_E_MATA_JUNTA",
                    List.of(janela),
                    new EntradaViga(new BigDecimal("0.12"), new BigDecimal("25"), null, null, null),
                    new EntradaPilar(
                        new BigDecimal("3.00"), "EXTREMIDADE", new BigDecimal("0.19"))))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("não pode ser combinada com estrutura de concreto");
  }

  @Test
  void deveTratarEspessuraLivreComoBitolaFisicaProporcionalDeMadeira() {
    ResultadoAnaliseGeometrica resultado =
        analiseGeometricaService.analisar(
            new BigDecimal("8.00"),
            new BigDecimal("2.80"),
            new BigDecimal("0.20"),
            "TABUA_E_MATA_JUNTA",
            List.of());

    assertThat(resultado.estimativaMaterial().aplicavel()).isTrue();
    assertThat(resultado.estimativaMaterial().componentes()).isNotEmpty();
    assertThat(resultado.estimativaMaterial().aviso()).isBlank();
    assertThat(resultado.estimativaMaterial().memoriaCalculo())
        .contains("20 cm", "tábua de 5 cm", "mata-juntas de 2.4 cm", "seções físicas");
  }

  @Test
  void deveUsarComprimentoDoPainelComoVaoDaViga() {
    ResultadoAnaliseGeometrica resultado =
        analiseGeometricaService.analisar(
            new BigDecimal("6.00"),
            new BigDecimal("3.00"),
            new BigDecimal("0.09"),
            "BLOCO_CERAMICO",
            List.of(),
            new EntradaViga(new BigDecimal("0.12"), new BigDecimal("25"), null, null, null));

    assertThat(resultado.distribuicaoEstrutural().quantidadePaineis()).isEqualTo(1);
    assertThat(resultado.distribuicaoEstrutural().paineis().getFirst().resultadoViga().vao())
        .isEqualByComparingTo("6.00");
  }

  @Test
  void deveDividirParedeExtensaEComporCadaPilarComAsVigasConectadas() {
    ResultadoAnaliseGeometrica resultado =
        analiseGeometricaService.analisar(
            new BigDecimal("70.00"),
            new BigDecimal("3.00"),
            new BigDecimal("0.09"),
            "BLOCO_CERAMICO",
            List.of(),
            new EntradaViga(
                new BigDecimal("0.12"),
                new BigDecimal("25"),
                null,
                null,
                null,
                null,
                null,
                null,
                null),
            new EntradaPilar(new BigDecimal("3.00"), "EXTREMIDADE", new BigDecimal("0.19")));

    var distribuicao = resultado.distribuicaoEstrutural();
    assertThat(distribuicao.quantidadePaineis()).isEqualTo(16);
    assertThat(distribuicao.quantidadePilares()).isEqualTo(17);
    assertThat(distribuicao.paineis())
        .allSatisfy(painel -> assertThat(painel.comprimento()).isEqualByComparingTo("4.375"));
    assertThat(distribuicao.paineis().getFirst().resultadoViga().vao())
        .isEqualByComparingTo("4.375");
    assertThat(distribuicao.pilares().getFirst().classificacao()).isEqualTo("EXTREMIDADE");
    assertThat(distribuicao.pilares().get(1).classificacao()).isEqualTo("INTERMEDIARIO");
    assertThat(distribuicao.pilares().get(1).resultadoPilar().solicitacaoVigaDeCalculo())
        .isGreaterThan(
            distribuicao.pilares().getFirst().resultadoPilar().solicitacaoVigaDeCalculo());
    assertThat(distribuicao.estadoVerificacaoEstrutural()).isEqualTo("NAO_VERIFICADO");
    assertThat(resultado.avaliacaoConfiguracao().estado().name())
        .isEqualTo("CONFIGURACAO_COERENTE");
    assertThat(resultado.avaliacaoConfiguracao().impedimentos()).isEmpty();
    assertThat(resultado.avaliacaoConfiguracao().ressalvas()).isEmpty();
  }

  @Test
  void deveRecusarPilaresExtremosQueNaoCabemDentroDoComprimentoDaParede() {
    assertThatThrownBy(
            () ->
                analiseGeometricaService.analisar(
                    new BigDecimal("0.30"),
                    new BigDecimal("3.00"),
                    new BigDecimal("0.09"),
                    "BLOCO_CERAMICO",
                    List.of(),
                    new EntradaViga(new BigDecimal("0.12"), new BigDecimal("25"), null, null, null),
                    new EntradaPilar(
                        new BigDecimal("3.00"), "EXTREMIDADE", new BigDecimal("0.19"))))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage(
            "A parede deve comportar integralmente os dois pilares extremos dentro do comprimento informado");
  }

  @Test
  void deveReservarAEspessuraDaLajeDentroDaAlturaDaParede() {
    Abertura janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.00"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("2.00"),
            new BigDecimal("1.75"));
    EntradaViga vigaComLaje =
        new EntradaViga(
            new BigDecimal("0.12"),
            new BigDecimal("25"),
            null,
            new BigDecimal("15.00"),
            new BigDecimal("0.20"),
            null,
            null,
            null,
            null);

    assertThatThrownBy(
            () ->
                analiseGeometricaService.analisar(
                    new BigDecimal("8.00"),
                    new BigDecimal("3.00"),
                    new BigDecimal("0.09"),
                    "BLOCO_CERAMICO",
                    List.of(janela),
                    vigaComLaje))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessage("A abertura e sua zona técnica não podem atravessar a faixa ocupada pela laje");
  }

  @Test
  void deveClassificarComoInadequadaAberturaSobreJuntaEPilar() {
    Abertura portaCentral =
        new Abertura(
            TipoAbertura.PORTA,
            new BigDecimal("0.90"),
            new BigDecimal("2.10"),
            1,
            new BigDecimal("4.00"),
            BigDecimal.ZERO);

    ResultadoAnaliseGeometrica resultado =
        analiseGeometricaService.analisar(
            new BigDecimal("8.00"),
            new BigDecimal("3.00"),
            new BigDecimal("0.09"),
            "BLOCO_CERAMICO",
            List.of(portaCentral),
            new EntradaViga(new BigDecimal("0.12"), new BigDecimal("25"), null, null, null),
            new EntradaPilar(new BigDecimal("3.00"), "EXTREMIDADE", new BigDecimal("0.19")));

    assertThat(resultado.avaliacaoConfiguracao().estado().name())
        .isEqualTo("CONFIGURACAO_INADEQUADA");
    assertThat(resultado.avaliacaoConfiguracao().impedimentos())
        .anyMatch(motivo -> motivo.contains("Porta 1 atravessa uma junta"))
        .anyMatch(motivo -> motivo.contains("Porta 1 atravessa a seção física de um pilar"));
  }

  @Test
  void deveAnalisarParedeDoExemploComPortaForaDoApoioCentral() {
    Abertura porta =
        new Abertura(
            TipoAbertura.PORTA,
            new BigDecimal("0.90"),
            new BigDecimal("2.10"),
            1,
            new BigDecimal("2.50"),
            BigDecimal.ZERO);
    ResultadoAnaliseGeometrica resultado =
        analiseGeometricaService.analisar(
            new BigDecimal("8.00"),
            new BigDecimal("2.80"),
            new BigDecimal("0.09"),
            "BLOCO_CERAMICO",
            List.of(porta),
            new EntradaViga(new BigDecimal("0.60"), new BigDecimal("25"), null, null, null),
            new EntradaPilar(new BigDecimal("2.80"), "EXTREMIDADE", new BigDecimal("0.19")));
    assertThat(resultado.areaAberturas()).isEqualByComparingTo("1.89");
    assertThat(resultado.areaLiquida()).isEqualByComparingTo("20.51");
    assertThat(resultado.avaliacaoConfiguracao().estado().name())
        .isEqualTo("CONFIGURACAO_COERENTE");
    assertThat(resultado.avaliacaoConfiguracao().impedimentos()).isEmpty();
    assertThat(resultado.distribuicaoEstrutural().paineis())
        .allSatisfy(
            painel -> {
              assertThat(painel.resultadoViga().cargaCaracteristicaTotal()).isPositive();
              assertThat(painel.resultadoViga().reacaoApoioA()).isPositive();
              assertThat(painel.resultadoViga().reacaoApoioB()).isPositive();
            });
    assertThat(resultado.distribuicaoEstrutural().pilares())
        .allSatisfy(
            pilar -> assertThat(pilar.resultadoPilar().solicitacaoTotalDeCalculo()).isPositive());
  }

  @Test
  void devePreservarCincoCentimetrosEntreContravergaEPilarIntermediario() {
    Abertura janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.00"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("3.00"),
            new BigDecimal("1.00"));

    ResultadoAnaliseGeometrica resultado =
        analiseGeometricaService.analisar(
            new BigDecimal("8.00"),
            new BigDecimal("3.00"),
            new BigDecimal("0.09"),
            "BLOCO_CERAMICO",
            List.of(janela),
            new EntradaViga(new BigDecimal("0.12"), new BigDecimal("25"), null, null, null),
            new EntradaPilar(new BigDecimal("3.00"), "INTERMEDIARIO", new BigDecimal("0.19")));

    assertThat(resultado.avaliacaoConfiguracao().impedimentos())
        .anyMatch(
            motivo ->
                motivo.contains("Contraverga da abertura 1 não preserva os 5 cm até um apoio"));
  }

  @Test
  void deveIdentificarAberturasPorTipoESequenciaGlobalNosConflitos() {
    List<Abertura> aberturas =
        List.of(
            new Abertura(
                TipoAbertura.JANELA,
                new BigDecimal("0.60"),
                new BigDecimal("0.60"),
                1,
                new BigDecimal("1.00"),
                new BigDecimal("1.00")),
            new Abertura(
                TipoAbertura.PORTA,
                new BigDecimal("0.90"),
                new BigDecimal("2.10"),
                1,
                new BigDecimal("4.00"),
                BigDecimal.ZERO),
            new Abertura(
                TipoAbertura.JANELA,
                new BigDecimal("0.90"),
                new BigDecimal("0.60"),
                1,
                new BigDecimal("4.00"),
                new BigDecimal("2.30")));

    ResultadoAnaliseGeometrica resultado =
        analiseGeometricaService.analisar(
            new BigDecimal("8.00"),
            new BigDecimal("3.00"),
            new BigDecimal("0.09"),
            "BLOCO_CERAMICO",
            aberturas,
            new EntradaViga(new BigDecimal("0.12"), new BigDecimal("25"), null, null, null),
            new EntradaPilar(new BigDecimal("3.00"), "EXTREMIDADE", new BigDecimal("0.19")));

    assertThat(resultado.avaliacaoConfiguracao().impedimentos())
        .anyMatch(motivo -> motivo.startsWith("Porta 2 atravessa uma junta"))
        .anyMatch(motivo -> motivo.startsWith("Janela 3 atravessa uma junta"));
  }
}
