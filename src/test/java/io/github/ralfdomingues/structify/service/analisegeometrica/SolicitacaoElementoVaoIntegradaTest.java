package io.github.ralfdomingues.structify.service.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoElementoVao;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class SolicitacaoElementoVaoIntegradaTest {
  private final AnaliseGeometricaService service = new AnaliseGeometricaService();

  @Test
  void deveConservarCargaDaFaixaDaVergaECalcularPesoProprioDaContraverga() {
    var resultado =
        service.analisar(
            bd("4"),
            bd("3"),
            bd("0.09"),
            "BLOCO_CERAMICO",
            List.of(
                new Abertura(TipoAbertura.JANELA, bd("1.2"), bd("1.2"), 1, bd("2"), bd("0.8"))));
    var verga =
        resultado.elementosVao().stream()
            .filter(elemento -> elemento.tipoElemento() == TipoElementoVao.VERGA)
            .findFirst()
            .orElseThrow();
    var contraverga =
        resultado.elementosVao().stream()
            .filter(elemento -> elemento.tipoElemento() == TipoElementoVao.CONTRAVERGA)
            .findFirst()
            .orElseThrow();
    var solicitacao = verga.solicitacao();

    assertThat(solicitacao.aplicavel()).isTrue();
    assertThat(solicitacao.areaTributaria()).isEqualByComparingTo("1.08");
    assertThat(solicitacao.pesoPorArea()).isEqualByComparingTo("0.7");
    assertThat(solicitacao.cargaCaracteristicaTotal()).isEqualByComparingTo("0.756");
    assertThat(solicitacao.reacaoEsquerda()).isEqualByComparingTo("0.378");
    assertThat(solicitacao.reacaoDireita()).isEqualByComparingTo("0.378");
    assertThat(solicitacao.reacaoEsquerda().add(solicitacao.reacaoDireita()))
        .isEqualByComparingTo(solicitacao.cargaCaracteristicaTotal());
    assertThat(solicitacao.limiteCarga().estado()).isEqualTo("CALCULADO_COMPARAVEL");
    assertThat(solicitacao.limiteCarga().cargaSolicitanteKN()).isPositive();
    assertThat(solicitacao.limiteCarga().limiteResistenteKN()).isPositive();
    assertThat(contraverga.solicitacao().aplicavel()).isTrue();
    assertThat(contraverga.inicioHorizontal()).isEqualByComparingTo("1.0");
    assertThat(contraverga.fimHorizontal()).isEqualByComparingTo("3.0");
    assertThat(contraverga.comprimento()).isEqualByComparingTo("2.0");
    assertThat(contraverga.base()).isEqualByComparingTo("0.7");
    assertThat(contraverga.topo()).isEqualByComparingTo("0.8");
    assertThat(contraverga.espessuraAdotada()).isEqualByComparingTo("0.10");
    assertThat(contraverga.solicitacao().areaTributaria()).isEqualByComparingTo("0.20");
    assertThat(contraverga.solicitacao().pesoPorArea()).isEqualByComparingTo("2.5");
    assertThat(contraverga.solicitacao().cargaCaracteristicaTotal()).isEqualByComparingTo("0.500");
    assertThat(contraverga.solicitacao().reacaoEsquerda()).isNull();
    assertThat(contraverga.solicitacao().reacaoDireita()).isNull();
    assertThat(contraverga.solicitacao().limiteCarga().estado()).isEqualTo("CALCULADO_COMPARAVEL");
    assertThat(contraverga.solicitacao().limiteCarga().cargaSolicitanteKN()).isPositive();
    assertThat(contraverga.solicitacao().limiteCarga().limiteResistenteKN()).isPositive();
    assertThat(contraverga.solicitacao().limiteCarga().limitacoes())
        .contains("vão livre", "apoio contínuo");
    assertThat(resultado.resultadosRegrasTecnicas().getFirst().valor())
        .isEqualByComparingTo("1.848");
  }

  @Test
  void devePararFaixaDeAlvenariaAbaixoDaLaje() {
    var entradaViga =
        new EntradaViga(bd("0.12"), bd("25"), null, bd("10"), bd("0.12"), null, null, null, null);
    var resultado =
        service.analisar(
            bd("4"),
            bd("3"),
            bd("0.09"),
            "BLOCO_CERAMICO",
            List.of(new Abertura(TipoAbertura.PORTA, bd("0.8"), bd("2.1"), 1, bd("2"), null)),
            entradaViga);
    var solicitacao = resultado.elementosVao().getFirst().solicitacao();
    assertThat(solicitacao.areaTributaria()).isEqualByComparingTo("0.544");
    assertThat(solicitacao.cargaCaracteristicaTotal()).isEqualByComparingTo("0.3808");
    assertThat(solicitacao.reacaoEsquerda().add(solicitacao.reacaoDireita()))
        .isEqualByComparingTo(solicitacao.cargaCaracteristicaTotal());
  }

  @Test
  void deveUsarPesoPorAreaNominalSemRetrodividirCargaLinearArredondada() {
    var resultado =
        service.analisar(
            bd("4"),
            bd("2.85"),
            bd("0.09"),
            "BLOCO_CERAMICO",
            List.of(
                new Abertura(TipoAbertura.JANELA, bd("1.2"), bd("1.2"), 1, bd("2"), bd("0.8"))));
    var verga =
        resultado.elementosVao().stream()
            .filter(elemento -> elemento.tipoElemento() == TipoElementoVao.VERGA)
            .findFirst()
            .orElseThrow();

    assertThat(resultado.resultadosRegrasTecnicas().getFirst().valor())
        .isEqualByComparingTo("1.743");
    assertThat(verga.solicitacao().pesoPorArea()).isEqualByComparingTo("0.7");
  }

  @Test
  void deveRecusarFaixaQuandoOutraAberturaInterferirAcimaDaVerga() {
    var resultado =
        service.analisar(
            bd("4"),
            bd("3"),
            bd("0.09"),
            "BLOCO_CERAMICO",
            List.of(
                new Abertura(TipoAbertura.JANELA, bd("0.8"), bd("0.6"), 1, bd("2"), bd("0.6")),
                new Abertura(TipoAbertura.JANELA, bd("0.8"), bd("0.6"), 1, bd("2"), bd("1.8"))));
    assertThat(resultado.elementosVao().getFirst().solicitacao().aplicavel()).isFalse();
    assertThat(resultado.elementosVao().getFirst().solicitacao().memoriaCalculo())
        .contains("Outra abertura intercepta");
    assertThat(resultado.elementosVao().getFirst().solicitacao().limiteCarga().estado())
        .isEqualTo("DADOS_INSUFICIENTES");
  }

  private BigDecimal bd(String valor) {
    return new BigDecimal(valor);
  }
}
