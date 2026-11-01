package io.github.ralfdomingues.structify.service.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class AnalisadorCasaAraucariaTest {
  private final AnalisadorCasaAraucaria analisador = new AnalisadorCasaAraucaria();

  @Test
  void calculaCasaAraucariaParaMaterialDeTabuas() {
    var resultado =
        analisador.analisar(
            bd("10"),
            bd("3"),
            bd("0.12"),
            Material.TABUA_E_MATA_JUNTA.codigo(),
            List.of(),
            bd("0.08"),
            true,
            null,
            null,
            null,
            List.of());

    assertEquals(2, resultado.paineis().size());
    var painel1 = resultado.paineis().get(0);
    var painel2 = resultado.paineis().get(1);
    assertThat(painel1.inicio()).isEqualByComparingTo("0");
    assertThat(painel1.fim()).isEqualByComparingTo("5");
    assertThat(painel1.inicioVedacao()).isEqualByComparingTo("0.10");
    assertThat(painel1.fimVedacao()).isEqualByComparingTo("4.95");
    assertThat(painel2.inicioVedacao()).isEqualByComparingTo("5.05");
    assertThat(painel2.fimVedacao()).isEqualByComparingTo("9.90");
    assertThat(painel1.vedacao().areaTabuas()).isEqualByComparingTo("14.55");
    assertThat(painel2.vedacao().areaTabuas()).isEqualByComparingTo("14.55");
    assertThat(painel1.vedacao().volumeTabuas()).isEqualByComparingTo("0.4365");
    assertThat(painel2.vedacao().volumeTabuas()).isEqualByComparingTo("0.4365");
    assertThat(painel1.vedacao().quantidadeMataJuntas()).isEqualTo(32);
    assertThat(painel2.vedacao().quantidadeMataJuntas()).isEqualTo(32);
    assertThat(painel1.vedacao().metrosMataJuntas()).isEqualByComparingTo("96");
    assertThat(painel2.vedacao().metrosMataJuntas()).isEqualByComparingTo("96");
    assertThat(resultado.volumeVedacao()).isEqualByComparingTo("1.038888");
    assertThat(resultado.inventarioEstrutura().volumeTotal()).isEqualByComparingTo("0.850000");
    assertThat(resultado.volumeTotalMadeira()).isEqualByComparingTo("1.888888");
    assertThat(resultado.pisoSuperior()).isNull();
    var pilares =
        resultado
            .inventarioEstrutura()
            .pecasDoTipo(
                io.github.ralfdomingues.structify.dominio.madeira.InventarioEstruturaMadeira
                    .TipoPeca.PILAR);
    assertThat(pilares).hasSize(3);
    assertThat(pilares.get(0).inicioHorizontal()).isEqualByComparingTo("0");
    assertThat(pilares.get(1).inicioHorizontal()).isEqualByComparingTo("5");
    assertThat(pilares.get(2).inicioHorizontal()).isEqualByComparingTo("10");
    assertThat(resultado.limitacoes()).contains("Piso superior ausente desta análise");
  }

  @Test
  void distribuiAberturaInteiraNoPainelEDerivaOEstimuloDoBaldrame() {
    var janela = new Abertura(TipoAbertura.JANELA, bd("1"), bd("1"), 1, bd("2.5"), bd("1"));
    var resultado =
        analisador.analisar(
            bd("10"),
            bd("3"),
            bd("0.12"),
            Material.TABUA_E_MATA_JUNTA.codigo(),
            List.of(janela),
            bd("0.08"),
            true,
            null,
            null,
            null,
            List.of());
    var painel1 = resultado.paineis().get(0).vedacao();
    var painel2 = resultado.paineis().get(1).vedacao();

    assertThat(painel1.areaTabuas()).isEqualByComparingTo("13.55");
    assertThat(painel2.areaTabuas()).isEqualByComparingTo("14.55");
    assertThat(painel1.volumeTabuas()).isEqualByComparingTo("0.4065");
    assertThat(painel2.volumeTabuas()).isEqualByComparingTo("0.4365");
    assertThat(painel1.quantidadeMataJuntas()).isEqualTo(38);
    assertThat(painel2.quantidadeMataJuntas()).isEqualTo(32);
    assertThat(painel1.metrosMataJuntas()).isEqualByComparingTo("90");
    assertThat(painel2.metrosMataJuntas()).isEqualByComparingTo("96");
    assertThat(resultado.volumeVedacao()).isEqualByComparingTo("1.003704");
    assertThat(parcelaVedacao(resultado.solicitacoes().baldrames().get(0)))
        .isEqualByComparingTo("0.522564966000");
    assertThat(parcelaVedacao(resultado.solicitacoes().baldrames().get(1)))
        .isEqualByComparingTo("0.560532020400");
  }

  private BigDecimal parcelaVedacao(
      io.github.ralfdomingues.structify.dominio.madeira.CalculadoraVigaMadeira.Resultado viga) {
    return viga.parcelasCarga().stream()
        .filter(parcela -> parcela.codigo().equals("VEDACAO"))
        .map(
            io.github.ralfdomingues.structify.dominio.madeira.CalculadoraVigaMadeira.ParcelaCarga
                ::valorLinear)
        .findFirst()
        .orElseThrow();
  }

  @Test
  void rejeitaMaterialQueNaoSejaCasaAraucaria() {
    var excecao =
        assertThrows(
            AnaliseGeometricaInvalidaException.class,
            () ->
                analisador.analisar(
                    bd("6"),
                    bd("3"),
                    bd("0.12"),
                    Material.BLOCO_CERAMICO.codigo(),
                    List.of(),
                    bd("0.08"),
                    true,
                    null,
                    null,
                    null,
                    List.of()));
    assertEquals(
        "Estrutura de madeira exige vedação de tábuas e mata-juntas", excecao.getMessage());
  }

  private BigDecimal bd(String valor) {
    return new BigDecimal(valor);
  }
}
