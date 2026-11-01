package io.github.ralfdomingues.structify.dominio.regratecnica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.ComposicaoMadeiraTradicional;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Avalia o limite axial teórico das tábuas da vedação de madeira. */
final class AvaliadorResistenciaVedacaoMadeira {
  private static final BigDecimal FC0K_C14 = new BigDecimal("16");
  private static final BigDecimal E005_C14_GPA = new BigDecimal("4.7");
  private final CalculadoraLimiteAxialTabuas calculadoraTabuas = new CalculadoraLimiteAxialTabuas();

  ResultadoRegraTecnica avaliar(Parede parede, BigDecimal cargaLinear, String perfil) {
    // Faixa íntegra de 1 m: apenas as tábuas verticais resistem; mata-juntas entram na ação.
    BigDecimal espessuraTabua = ComposicaoMadeiraTradicional.parametros(parede).espessuraTabua();
    var calculo =
        calculadoraTabuas.calcular(parede.altura(), espessuraTabua, FC0K_C14, E005_C14_GPA);
    BigDecimal limite = calculo.limiteTeoricoKNPorM().setScale(4, RoundingMode.HALF_UP);
    BigDecimal esbeltez = calculo.esbeltez();
    boolean foraFaixaNormativa = esbeltez.compareTo(new BigDecimal("140")) > 0;
    String fonte =
        "ABNT NBR 7190-1:2022, Tabela 3 (C14: fc0,k = 16 MPa; E0,05 = 4,7 GPa), itens 6.3.3 e 6.5.3; fórmula clássica de Euler para barra biarticulada.";
    String memoria =
        "Faixa íntegra de 1 m com tábuas verticais de "
            + espessuraTabua.multiply(new BigDecimal("100")).stripTrailingZeros().toPlainString()
            + " cm do mesmo perfil usado no inventário, sem contribuição resistente das mata-juntas. "
            + "A = 1 x t = "
            + calculo.areaM2PorM()
            + " m²/m; Imin = 1 x t³/12 = "
            + calculo.inerciaM4PorM()
            + " m⁴/m; Nseção,k = A x fc0,k = "
            + calculo.limiteSecaoKNPorM()
            + " kN/m; "
            + "NEuler,k = pi² x E0,05 x Imin / H² = "
            + calculo.limiteEulerKNPorM()
            + " kN/m; "
            + "limite teórico = min(Nseção,k, NEuler,k) = "
            + limite
            + " kN/m. "
            + "Gk = "
            + cargaLinear
            + " kN/m, incluindo o peso das mata-juntas. "
            + "Esbeltez geométrica H/(t/raiz(12)) = "
            + esbeltez
            + " (limite normativo 140). "
            + "Espessura informada "
            + parede.espessura()
            + " m: bitola física proporcional à referência de 10 cm de parede e tábua de 2,5 cm.";
    String ressalva =
        "Estimativa mecânica característica condicionada a cada tábua apoiar-se no baldrame e ter translação lateral impedida no topo e na base, com rotação livre. "
            + (foraFaixaNormativa
                ? "A esbeltez supera 140: "
                : "Os vínculos ainda não foram comprovados: ")
            + "o resultado não é resistência de cálculo da NBR 7190 nem aprovação da parede. "
            + "Sem vínculos confirmados, o limite real pode ser menor; aberturas, continuidade, excentricidade, flexão lateral, ligações e apoio não foram verificados.";
    return new ResultadoRegraTecnica(
        RegraResistenciaParede.CODIGO,
        "Limite axial teórico da vedação de tábuas",
        NivelResultadoRegra.INFORMACAO,
        true,
        "Gk " + cargaLinear + " kN/m; limite elástico teórico " + limite + " kN/m.",
        limite,
        "kN/m",
        memoria,
        fonte,
        ressalva,
        "2.1.0",
        "Comparação característica de peso próprio e flambagem elástica de uma faixa íntegra hipoteticamente apoiada.",
        "Perfil C14 didático e tábuas biarticuladas sem travamento intermediário; apoios ainda não comprovados.",
        fonte,
        "MODELO TEORICO CONDICIONAL",
        "NAO_VERIFICADO",
        "Limite axial elástico característico por metro",
        perfil,
        "Faixa íntegra de 1 m da vedação",
        "RESISTENCIA — MODELO MECANICO CONDICIONAL");
  }
}
