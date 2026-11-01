package io.github.ralfdomingues.structify.dominio.regratecnica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Avalia a compressão axial preliminar de alvenaria pelo perfil experimental adotado. */
final class AvaliadorResistenciaAlvenaria {
  private static final BigDecimal FATOR_PAREDE_PRISMA = new BigDecimal("0.70");
  private static final BigDecimal GAMMA_ALVENARIA = new BigDecimal("3.0");
  private static final BigDecimal GAMMA_PERMANENTE = new BigDecimal("1.40");
  private static final BigDecimal LIMITE_ESBELTEZ_REFERENCIA = new BigDecimal("30");
  private static final BigDecimal DENOMINADOR_ESBELTEZ = new BigDecimal("40");
  private static final String FONTE_ESTUDO =
      "Oliveira et al. (2017), Edificacoes em alvenaria resistente na regiao metropolitana do Recife, Ambiente Construido 17(2), Tabelas 1, 5 e 6, DOI 10.1590/s1678-86212017000200152";
  private static final String FONTE_MODELO =
      "ABNT NBR 16868-1:2020, itens 6.2.2.3, 8.8.3 (Tabela 7, edificio tipo 2), 10.1.2 e 11.2.1; ABNT NBR 6120:2019, Tabela 2; "
          + FONTE_ESTUDO;
  private final SeletorPerfilPrismaAlvenaria seletorPerfil = new SeletorPerfilPrismaAlvenaria();

  ResultadoRegraTecnica avaliar(
      Parede parede, Material material, BigDecimal cargaLinear, String perfil) {
    // As cargas características são de prismas de bloco de 9 cm sem revestimento.
    // A tensão do perfil é mantida constante ao variar a seção: hipótese didática, não ensaio dos
    // demais blocos.
    var perfilPrisma = seletorPerfil.selecionar(material);
    BigDecimal comprimentoBloco = perfilPrisma.comprimentoBloco();
    BigDecimal cargaPrisma = perfilPrisma.cargaPrisma();
    BigDecimal areaPrisma = new BigDecimal("0.09").multiply(comprimentoBloco);
    BigDecimal fpk =
        cargaPrisma.divide(areaPrisma.multiply(new BigDecimal("1000")), 12, RoundingMode.HALF_UP);
    BigDecimal fk = fpk.multiply(FATOR_PAREDE_PRISMA);
    BigDecimal resistenciaBruta =
        fk.multiply(parede.espessura())
            .multiply(new BigDecimal("1000"))
            .setScale(4, RoundingMode.HALF_UP);
    BigDecimal lambda = parede.altura().divide(parede.espessura(), 12, RoundingMode.HALF_UP);
    BigDecimal solicitacao =
        cargaLinear.multiply(GAMMA_PERMANENTE).setScale(4, RoundingMode.HALF_UP);
    boolean dentroFaixa = lambda.compareTo(LIMITE_ESBELTEZ_REFERENCIA) <= 0;
    BigDecimal limite = null;
    BigDecimal redutor = null;
    if (dentroFaixa) {
      BigDecimal razao = lambda.divide(DENOMINADOR_ESBELTEZ, 12, RoundingMode.HALF_UP);
      redutor = BigDecimal.ONE.subtract(razao.pow(3));
      limite = resistenciaBruta.multiply(redutor).divide(GAMMA_ALVENARIA, 4, RoundingMode.HALF_UP);
    }
    String memoria =
        "Perfil experimental adotado: carga caracteristica do prisma "
            + cargaPrisma
            + " kN / area bruta (0,09 m x "
            + comprimentoBloco
            + " m) = fpk "
            + fpk.setScale(4, RoundingMode.HALF_UP)
            + " MPa; fk = 0,70 x fpk = "
            + fk.setScale(4, RoundingMode.HALF_UP)
            + " MPa. Espessura da parede "
            + parede.espessura()
            + " m; altura efetiva conservadora igual a altura informada "
            + parede.altura()
            + " m; lambda = "
            + lambda.setScale(2, RoundingMode.HALF_UP)
            + "; NRk,bruta = 1000 x espessura x fk = "
            + resistenciaBruta
            + " kN/m."
            + (dentroFaixa
                ? " R = 1 - (lambda/40)^3 = "
                    + redutor.setScale(4, RoundingMode.HALF_UP)
                    + "; NRd = NRk,bruta x R / 3 = "
                    + limite
                    + " kN/m."
                : " A esbeltez excede 30; NRd nao e formado pelo procedimento simplificado.")
            + " NEd = 1,40 x Gk = 1,40 x "
            + cargaLinear
            + " = "
            + solicitacao
            + " kN/m.";
    String ressalva =
        "Modelo axial preliminar por faixa integra de 1 m, sem revestimento, com perfil de prisma ensaiado de 9 cm adotado para a familia de blocos. A mudanca de espessura altera area e esbeltez, mas a resistencia do produto real, excentricidade, aberturas, ligacoes e cargas recebidas acima da vedacao nao estao comprovadas por este par."
            + (dentroFaixa
                ? ""
                : " A esbeltez ultrapassa 30; o valor exibido e apenas a resistencia bruta de referencia, sem reducao de esbeltez nem classificacao como capacidade de calculo.");
    return new ResultadoRegraTecnica(
        RegraResistenciaParede.CODIGO,
        "Compressao axial preliminar da vedacao",
        NivelResultadoRegra.INFORMACAO,
        true,
        "Solicitacao de calculo "
            + solicitacao
            + " kN/m; "
            + (dentroFaixa
                ? "resistencia axial de calculo do perfil " + limite
                : "resistencia axial bruta de referencia " + resistenciaBruta)
            + " kN/m.",
        dentroFaixa ? limite : resistenciaBruta,
        "kN/m",
        memoria,
        FONTE_MODELO,
        ressalva,
        "2.0.0",
        "Estimativa da compressao axial uniforme causada pelo peso proprio do perfil de referencia.",
        "Perfil experimental adotado; espessura geometrica informada aplicada a area e esbeltez.",
        FONTE_MODELO,
        dentroFaixa ? "ESTIMATIVA PARAMETRICA" : "REFERENCIA BRUTA FORA DA FAIXA DE ESBELTEZ",
        "NAO_VERIFICADO",
        dentroFaixa
            ? "Resistencia axial de calculo por metro"
            : "Resistencia axial bruta de referencia por metro",
        perfil,
        "Faixa integra de 1 m da vedacao",
        "RESISTENCIA — PERFIL AXIAL PRELIMINAR");
  }
}
