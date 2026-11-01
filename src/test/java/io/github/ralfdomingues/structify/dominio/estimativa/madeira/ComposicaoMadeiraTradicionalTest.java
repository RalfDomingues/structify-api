package io.github.ralfdomingues.structify.dominio.estimativa.madeira;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.dominio.estimativa.CalculadoraEstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaComponente;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class ComposicaoMadeiraTradicionalTest {
  private final ComposicaoMadeiraTradicional composicao = new ComposicaoMadeiraTradicional();

  @Test
  void espessuraDaParedeEscalaBitolaVolumesEPesoDaVedacao() {
    Parede dez = new Parede(new BigDecimal("4"), new BigDecimal("2.8"), new BigDecimal("0.10"));
    Parede quinze = new Parede(new BigDecimal("4"), new BigDecimal("2.8"), new BigDecimal("0.15"));
    var perfilDez = ComposicaoMadeiraTradicional.parametros(dez);
    var perfilQuinze = ComposicaoMadeiraTradicional.parametros(quinze);
    assertThat(perfilDez.espessuraTabua()).isEqualByComparingTo("0.025");
    assertThat(perfilQuinze.espessuraTabua()).isEqualByComparingTo("0.0375");
    assertThat(perfilQuinze.espessuraMataJunta()).isEqualByComparingTo("0.018");
    var inventarioDez = InventarioVedacaoMadeira.calcular(dez, List.of(), perfilDez);
    var inventarioQuinze = InventarioVedacaoMadeira.calcular(quinze, List.of(), perfilQuinze);
    assertThat(inventarioQuinze.volumeTabuas())
        .isEqualByComparingTo(inventarioDez.volumeTabuas().multiply(new BigDecimal("1.5")));
    assertThat(inventarioQuinze.volumeMataJuntas())
        .isEqualByComparingTo(inventarioDez.volumeMataJuntas().multiply(new BigDecimal("1.5")));
    assertThat(composicao.estimar(quinze, List.of(), Material.TABUA_E_MATA_JUNTA).memoriaCalculo())
        .contains("tábua de 3.75 cm", "mata-juntas de 1.8 cm");
  }

  @Test
  void usaPosicaoRealDoVaoNaModulacaoDeTrintaCentimetros() {
    Parede parede =
        new Parede(new BigDecimal("1.20"), new BigDecimal("3.00"), new BigDecimal("0.10"));
    Abertura sobreJunta =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("0.20"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("0.60"),
            new BigDecimal("1.00"));
    Abertura entreJuntas =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("0.20"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("0.75"),
            new BigDecimal("1.00"));

    assertThat(
            GeometriaMadeira.metrosMataJuntas(parede, List.of(sobreJunta), new BigDecimal("0.30")))
        .isEqualByComparingTo("16.00");
    assertThat(
            GeometriaMadeira.metrosMataJuntas(parede, List.of(entreJuntas), new BigDecimal("0.30")))
        .isEqualByComparingTo("18.00");
    assertThat(
            componente(
                    composicao.estimar(parede, List.of(sobreJunta), Material.TABUA_E_MATA_JUNTA),
                    "Mata-juntas nas duas faces")
                .memoriaCalculo())
        .contains("16.00 m instalados", "trechos físicos");
  }

  @Test
  void naoCriaPecasEstruturaisOuEnquadramentoAutomaticoNoFechamento() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.10"));
    List<Abertura> aberturas =
        List.of(
            new Abertura(TipoAbertura.PORTA, new BigDecimal("0.80"), new BigDecimal("2.10"), 1),
            new Abertura(TipoAbertura.JANELA, new BigDecimal("1.20"), new BigDecimal("1.00"), 2));

    EstimativaMaterial estimativa =
        composicao.estimar(parede, aberturas, Material.TABUA_E_MATA_JUNTA);

    assertThat(estimativa.quantidade()).isEqualByComparingTo("9");
    assertThat(estimativa.componentes()).hasSize(2);
    assertThat(componente(estimativa, "Tábuas verticais de fechamento").quantidade())
        .isEqualByComparingTo("9");
    assertThat(componente(estimativa, "Mata-juntas nas duas faces").memoriaCalculo())
        .contains("53.60 m instalados");
  }

  @Test
  void vaoDeAreaTotalZeraOFechamento() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.10"));
    var estimativa =
        composicao.estimar(
            parede,
            List.of(
                new Abertura(
                    TipoAbertura.JANELA, new BigDecimal("4.00"), new BigDecimal("3.00"), 1)),
            Material.TABUA_E_MATA_JUNTA);
    assertThat(estimativa.quantidade()).isEqualByComparingTo("0");
    assertThat(componente(estimativa, "Mata-juntas nas duas faces").quantidade())
        .isEqualByComparingTo("0");
  }

  @Test
  void fachadaDeEstimativaRecusaAberturaForaDaParede() {
    Parede parede =
        new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.10"));
    Abertura foraDaParede =
        new Abertura(
            TipoAbertura.JANELA,
            new BigDecimal("1.00"),
            new BigDecimal("1.00"),
            1,
            new BigDecimal("4.50"),
            new BigDecimal("1.00"));

    assertThatThrownBy(
            () ->
                new CalculadoraEstimativaMaterial()
                    .estimarMadeira(parede, List.of(foraDaParede), Material.TABUA_E_MATA_JUNTA))
        .isInstanceOf(AnaliseGeometricaInvalidaException.class);
  }

  private EstimativaComponente componente(EstimativaMaterial estimativa, String nome) {
    return estimativa.componentes().stream()
        .filter(componente -> componente.componente().equals(nome))
        .findFirst()
        .orElseThrow();
  }
}
