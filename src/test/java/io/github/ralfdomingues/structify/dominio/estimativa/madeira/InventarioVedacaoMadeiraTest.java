package io.github.ralfdomingues.structify.dominio.estimativa.madeira;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class InventarioVedacaoMadeiraTest {
  @Test
  void conservaComprimentoDesenhadoEVolumeInstaladoComJanelaDeslocada() {
    Parede parede =
        new Parede(new BigDecimal("1.20"), new BigDecimal("3.00"), new BigDecimal("0.10"));
    Abertura janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("0.20"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("0.60"),
            new BigDecimal("1.00"));
    var parametros =
        new InventarioVedacaoMadeira.Parametros(
            new BigDecimal("0.30"),
            new BigDecimal("0.025"),
            new BigDecimal("0.06"),
            new BigDecimal("0.012"));

    var inventario = InventarioVedacaoMadeira.calcular(parede, List.of(janela), parametros);

    assertThat(inventario.areaTabuas()).isEqualByComparingTo("3.40");
    assertThat(inventario.metrosMataJuntas()).isEqualByComparingTo("16.00");
    assertThat(inventario.volumeTabuas()).isEqualByComparingTo("0.085");
    assertThat(inventario.volumeMataJuntas()).isEqualByComparingTo("0.01152");
    assertThat(inventario.volumeTotal()).isEqualByComparingTo("0.09652");
    assertThat(inventario.trechosMataJuntas()).hasSize(8);
  }

  @Test
  void conservaAreaMataJuntasEVolumeEntrePaineisComVaoDeslocado() {
    Parede parede =
        new Parede(new BigDecimal("8.00"), new BigDecimal("3.00"), new BigDecimal("0.10"));
    Abertura janela =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.20"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("4.20"),
            new BigDecimal("1.00"));
    var parametros =
        new InventarioVedacaoMadeira.Parametros(
            new BigDecimal("0.30"),
            new BigDecimal("0.025"),
            new BigDecimal("0.06"),
            new BigDecimal("0.012"));
    var total = InventarioVedacaoMadeira.calcular(parede, List.of(janela), parametros);
    var esquerdo =
        InventarioVedacaoMadeira.calcularTrecho(
            parede, List.of(janela), parametros, BigDecimal.ZERO, new BigDecimal("4.00"));
    var direito =
        InventarioVedacaoMadeira.calcularTrecho(
            parede, List.of(janela), parametros, new BigDecimal("4.00"), new BigDecimal("8.00"));

    assertThat(esquerdo.areaTabuas().add(direito.areaTabuas()))
        .isEqualByComparingTo(total.areaTabuas());
    assertThat(esquerdo.metrosMataJuntas().add(direito.metrosMataJuntas()))
        .isEqualByComparingTo(total.metrosMataJuntas());
    assertThat(esquerdo.volumeTotal().add(direito.volumeTotal()))
        .isEqualByComparingTo(total.volumeTotal());
    assertThat(direito.areaTabuas()).isLessThan(esquerdo.areaTabuas());
  }

  @Test
  void recusaSobreposicaoEntreVaoLegadoEVaoPosicionado() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.10"));
    Abertura portaLegada =
        new Abertura(TipoAbertura.PORTA, new BigDecimal("0.80"), new BigDecimal("2.10"), 1);
    Abertura janelaPosicionada =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("0.60"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("0.50"),
            new BigDecimal("1.00"));
    assertThatThrownBy(
            () ->
                GeometriaMadeira.validarVaosResolvidos(
                    parede, List.of(portaLegada, janelaPosicionada)))
        .hasMessageContaining("não podem se sobrepor");
  }

  @Test
  void inventariosGlobalEPorTrechoRecusamVaosForaDaParedeESobrepostos() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.10"));
    var parametros =
        new InventarioVedacaoMadeira.Parametros(
            new BigDecimal("0.30"),
            new BigDecimal("0.025"),
            new BigDecimal("0.06"),
            new BigDecimal("0.012"));
    Abertura foraDaParede =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.00"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("4.50"),
            new BigDecimal("1.00"));
    Abertura primeira =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.00"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("2.00"),
            new BigDecimal("1.00"));
    Abertura sobreposta =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.00"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("2.20"),
            new BigDecimal("1.00"));

    assertThatThrownBy(
            () -> InventarioVedacaoMadeira.calcular(parede, List.of(foraDaParede), parametros))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("abertura");
    assertThatThrownBy(
            () ->
                InventarioVedacaoMadeira.calcularTrecho(
                    parede,
                    List.of(primeira, sobreposta),
                    parametros,
                    BigDecimal.ZERO,
                    new BigDecimal("2.00")))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class)
        .hasMessageContaining("entre si");
  }

  @Test
  void conservaTrechosEntreDuasJanelasEmpilhadasNaMesmaJunta() {
    Parede parede =
        new Parede(new BigDecimal("1.20"), new BigDecimal("3.00"), new BigDecimal("0.10"));
    var inferior =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("0.20"),
            new BigDecimal("0.50"),
            1,
            new BigDecimal("0.60"),
            new BigDecimal("0.50"));
    var superior =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("0.20"),
            new BigDecimal("0.50"),
            1,
            new BigDecimal("0.60"),
            new BigDecimal("1.50"));
    var parametros =
        new InventarioVedacaoMadeira.Parametros(
            new BigDecimal("0.30"),
            new BigDecimal("0.025"),
            new BigDecimal("0.06"),
            new BigDecimal("0.012"));
    var resultado =
        InventarioVedacaoMadeira.calcular(parede, List.of(inferior, superior), parametros);
    assertThat(resultado.metrosMataJuntas()).isEqualByComparingTo("16.00");
    assertThat(
            resultado.trechosMataJuntas().stream()
                .filter(trecho -> trecho.x().compareTo(new BigDecimal("0.60")) == 0))
        .hasSize(6);
  }
}
