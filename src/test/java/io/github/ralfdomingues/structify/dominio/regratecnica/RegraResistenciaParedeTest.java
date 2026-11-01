package io.github.ralfdomingues.structify.dominio.regratecnica;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RegraResistenciaParedeTest {
  private final RegraResistenciaParede regra = new RegraResistenciaParede();

  @ParameterizedTest(
      name = "{0} deve indicar ausência de limite de cálculo fora da faixa de esbeltez")
  @CsvSource({"BLOCO_CERAMICO, 0.09, 1.96", "BLOCO_CONCRETO, 0.09, 3.08"})
  void deveMostrarApenasReferenciaBrutaForaDaFaixaDeEsbeltez(
      String codigoMaterial, String espessura, String cargaLinear) {
    var resultado =
        regra.avaliar(
            new Parede(bd("8"), bd("2.8"), bd(espessura)),
            Material.valueOf(codigoMaterial),
            bd(cargaLinear));

    assertThat(resultado.valor()).isPositive();
    assertThat(resultado.unidade()).isEqualTo("kN/m");
    assertThat(resultado.aplicavel()).isTrue();
    assertThat(resultado.estadoVerificacaoEstrutural()).isEqualTo("NAO_VERIFICADO");
    assertThat(resultado.confiabilidadeRegra())
        .isEqualTo("REFERENCIA BRUTA FORA DA FAIXA DE ESBELTEZ");
    assertThat(resultado.memoriaCalculo()).contains("NRd nao e formado");
    assertThat(resultado.fonte()).isNotBlank();
    assertThat(resultado.limitacoes()).contains("sem reducao de esbeltez");
  }

  private BigDecimal bd(String valor) {
    return new BigDecimal(valor);
  }

  @Test
  void deveLimitarFaixaIntegraDeTabuasPelaFlambagemElastica() {
    var resultado =
        regra.avaliar(
            new Parede(bd("8"), bd("2.8"), bd("0.10")), Material.TABUA_E_MATA_JUNTA, bd("0.60"));

    // Oráculo independente: I = 0,025³/12 m⁴/m e Pcr = π² × 4,7·10⁶ × I / 2,8².
    assertThat(resultado.valor()).isBetween(bd("7.70"), bd("7.71"));
    assertThat(resultado.aplicavel()).isTrue();
    assertThat(resultado.confiabilidadeRegra()).isEqualTo("MODELO TEORICO CONDICIONAL");
    assertThat(resultado.estadoVerificacaoEstrutural()).isEqualTo("NAO_VERIFICADO");
    assertThat(resultado.memoriaCalculo()).contains("limite normativo 140").contains("Gk = 0.60");
    assertThat(resultado.limitacoes()).contains("não é resistência de cálculo");
  }

  @Test
  void limiteTeoricoAumentaComABitolaFisicaEDiminuiComAAltura() {
    var base =
        regra.avaliar(
            new Parede(bd("8"), bd("2.8"), bd("0.10")), Material.TABUA_E_MATA_JUNTA, bd("0.60"));
    var outraEspessura =
        regra.avaliar(
            new Parede(bd("8"), bd("2.8"), bd("0.15")), Material.TABUA_E_MATA_JUNTA, bd("0.60"));
    var alturaMaior =
        regra.avaliar(
            new Parede(bd("8"), bd("3.5"), bd("0.10")), Material.TABUA_E_MATA_JUNTA, bd("0.60"));
    assertThat(outraEspessura.valor()).isGreaterThan(base.valor());
    assertThat(outraEspessura.valor()).isBetween(bd("26.00"), bd("26.01"));
    assertThat(outraEspessura.memoriaCalculo()).contains("tábuas verticais de 3.75 cm");
    assertThat(alturaMaior.valor()).isLessThan(base.valor());
  }

  @ParameterizedTest
  @CsvSource({"BLOCO_CERAMICO, 1.96, 19.4539, 39.9013", "BLOCO_CONCRETO, 3.08, 29.3934, 60.2881"})
  void alvenariaDeDezEQuinzeCentimetrosAumentaAreaEReduzEsbeltez(
      String material, String carga, String esperadoDez, String esperadoQuinze) {
    var dez =
        regra.avaliar(
            new Parede(bd("8"), bd("2.8"), bd("0.10")), Material.valueOf(material), bd(carga));
    var quinze =
        regra.avaliar(
            new Parede(bd("8"), bd("2.8"), bd("0.15")), Material.valueOf(material), bd(carga));

    assertThat(dez.confiabilidadeRegra()).isEqualTo("ESTIMATIVA PARAMETRICA");
    assertThat(quinze.confiabilidadeRegra()).isEqualTo("ESTIMATIVA PARAMETRICA");
    assertThat(quinze.valor()).isGreaterThan(dez.valor());
    assertThat(dez.valor())
        .isCloseTo(bd(esperadoDez), org.assertj.core.data.Offset.offset(bd("0.001")));
    assertThat(quinze.valor())
        .isCloseTo(bd(esperadoQuinze), org.assertj.core.data.Offset.offset(bd("0.001")));
    assertThat(dez.memoriaCalculo()).contains("lambda = 28.00", "NRd =");
    assertThat(quinze.memoriaCalculo()).contains("lambda = 18.67", "NRd =");
  }

  @Test
  void alvenariaAplicaLimiteDeEsbeltezTrintaComIgualdadeInclusiva() {
    var abaixo =
        regra.avaliar(
            new Parede(bd("8"), bd("2.999"), bd("0.10")), Material.BLOCO_CERAMICO, bd("1.96"));
    var limite =
        regra.avaliar(
            new Parede(bd("8"), bd("3.000"), bd("0.10")), Material.BLOCO_CERAMICO, bd("1.96"));
    var acima =
        regra.avaliar(
            new Parede(bd("8"), bd("3.001"), bd("0.10")), Material.BLOCO_CERAMICO, bd("1.96"));

    assertThat(abaixo.confiabilidadeRegra()).isEqualTo("ESTIMATIVA PARAMETRICA");
    assertThat(limite.confiabilidadeRegra()).isEqualTo("ESTIMATIVA PARAMETRICA");
    assertThat(limite.memoriaCalculo()).contains("lambda = 30.00", "NRd =");
    assertThat(acima.confiabilidadeRegra()).isEqualTo("REFERENCIA BRUTA FORA DA FAIXA DE ESBELTEZ");
    assertThat(acima.memoriaCalculo()).contains("lambda = 30.01", "NRd nao e formado");
  }

  @Test
  void madeiraAplicaLimiteDeEsbeltezCentoEQuarentaNaFronteiraArredondada() {
    var abaixo =
        regra.avaliar(
            new Parede(bd("8"), bd("1.01026"), bd("0.10")),
            Material.TABUA_E_MATA_JUNTA,
            bd("0.60"));
    var limite =
        regra.avaliar(
            new Parede(bd("8"), bd("1.010362971"), bd("0.10")),
            Material.TABUA_E_MATA_JUNTA,
            bd("0.60"));
    var acima =
        regra.avaliar(
            new Parede(bd("8"), bd("1.01046"), bd("0.10")),
            Material.TABUA_E_MATA_JUNTA,
            bd("0.60"));

    assertThat(abaixo.memoriaCalculo()).contains("Esbeltez geométrica H/(t/raiz(12)) = 139.99");
    assertThat(abaixo.limitacoes()).contains("Os vínculos ainda não foram comprovados");
    assertThat(limite.memoriaCalculo()).contains("Esbeltez geométrica H/(t/raiz(12)) = 140.00");
    assertThat(limite.limitacoes()).contains("Os vínculos ainda não foram comprovados");
    assertThat(acima.memoriaCalculo()).contains("Esbeltez geométrica H/(t/raiz(12)) = 140.01");
    assertThat(acima.limitacoes()).contains("A esbeltez supera 140");
  }

  @Test
  void limiteDaTabuaNaoMudaQuandoApenasASolicitacaoMuda() {
    Parede parede = new Parede(bd("8"), bd("2.8"), bd("0.15"));
    var cargaMenor = regra.avaliar(parede, Material.TABUA_E_MATA_JUNTA, bd("0.40"));
    var cargaMaior = regra.avaliar(parede, Material.TABUA_E_MATA_JUNTA, bd("0.80"));
    assertThat(cargaMaior.valor()).isEqualByComparingTo(cargaMenor.valor());
    assertThat(cargaMenor.memoriaCalculo()).contains("Gk = 0.40");
    assertThat(cargaMaior.memoriaCalculo()).contains("Gk = 0.80");
    assertThat(regra.avaliar(parede, Material.TABUA_E_MATA_JUNTA, null).valor()).isNull();
    assertThat(regra.avaliar(parede, Material.BLOCO_CERAMICO, bd("-0.01")).valor()).isNull();
    assertThat(regra.avaliar(parede, Material.BLOCO_CONCRETO, null).valor()).isNull();
    assertThat(regra.avaliar(parede, Material.TABUA_E_MATA_JUNTA, bd("-0.01")).valor()).isNull();
  }

  @Test
  void mesmoNoTrechoCurtoNaoDeclaraApoiosNaoComprovados() {
    var resultado =
        regra.avaliar(
            new Parede(bd("1"), bd("0.20"), bd("0.15")), Material.TABUA_E_MATA_JUNTA, bd("0.05"));
    assertThat(resultado.limitacoes()).contains("vínculos ainda não foram comprovados");
    assertThat(resultado.estadoVerificacaoEstrutural()).isEqualTo("NAO_VERIFICADO");
  }

  @ParameterizedTest
  @CsvSource({"BLOCO_CERAMICO, 1.96, 2.24", "BLOCO_CONCRETO, 3.08, 3.52"})
  void limiteDaAlvenariaDiminuiComAlturaEnquantoPesoProprioAumenta(
      String material, String cargaBaixa, String cargaAlta) {
    var baixa =
        regra.avaliar(
            new Parede(bd("8"), bd("2.8"), bd("0.15")), Material.valueOf(material), bd(cargaBaixa));
    var alta =
        regra.avaliar(
            new Parede(bd("8"), bd("3.2"), bd("0.15")), Material.valueOf(material), bd(cargaAlta));
    assertThat(alta.valor()).isLessThan(baixa.valor());
    assertThat(alta.memoriaCalculo()).contains("NEd = 1,40 x Gk = 1,40 x " + cargaAlta);
  }
}
