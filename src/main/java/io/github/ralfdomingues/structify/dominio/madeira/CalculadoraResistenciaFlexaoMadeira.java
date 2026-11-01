package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Flexão simples reta da seção retangular. O perfil é uma hipótese interna de projeto: conífera
 * estrutural C14, classe de umidade 4 e carregamento de longa duração. Não representa
 * caracterização da madeira realmente instalada nem verifica estabilidade.
 */
public final class CalculadoraResistenciaFlexaoMadeira {
  private static final BigDecimal FMK_MPA =
      new BigDecimal("14"); // ABNT NBR 7190-1:2022, Tabela 3, C14
  private static final BigDecimal KMOD1 =
      new BigDecimal("0.70"); // Tabela 4, longa duração, madeira serrada
  private static final BigDecimal KMOD2 =
      new BigDecimal("0.70"); // Tabela 5, classe de umidade 4, madeira serrada
  private static final BigDecimal GAMMA_W = new BigDecimal("1.4"); // 5.8.5, tensões normais
  private static final BigDecimal GAMMA_G = new BigDecimal("1.3"); // 6.1, madeira em geral
  private static final BigDecimal GAMMA_Q =
      new BigDecimal("1.4"); // NBR 8681:2003, Tabela 5, edifício tipo 2
  private static final BigDecimal MIL = new BigDecimal("1000");
  private static final int ESCALA = 10;

  public Resultado calcular(
      BigDecimal larguraM,
      BigDecimal alturaM,
      BigDecimal momentoPermanenteKNm,
      BigDecimal momentoVariavelKNm) {
    return calcular(larguraM, alturaM, momentoPermanenteKNm, momentoVariavelKNm, null);
  }

  public Resultado calcular(
      BigDecimal larguraM,
      BigDecimal alturaM,
      BigDecimal momentoPermanenteKNm,
      BigDecimal momentoVariavelKNm,
      BigDecimal vaoM) {
    validarPositivo(larguraM, "Largura");
    validarPositivo(alturaM, "Altura");
    validarNaoNegativo(momentoPermanenteKNm, "Momento permanente");
    validarNaoNegativo(momentoVariavelKNm, "Momento variável");

    BigDecimal moduloResistenteM3 =
        larguraM.multiply(alturaM.pow(2)).divide(new BigDecimal("6"), ESCALA, RoundingMode.HALF_UP);
    BigDecimal kmod = KMOD1.multiply(KMOD2);
    BigDecimal fmdMPa = FMK_MPA.multiply(kmod).divide(GAMMA_W, ESCALA, RoundingMode.HALF_UP);
    // 1 MPa × 1 m³ = 1000 kN·m.
    BigDecimal momentoResistenteKNm = fmdMPa.multiply(moduloResistenteM3).multiply(MIL);
    BigDecimal momentoCalculoKNm =
        momentoPermanenteKNm.multiply(GAMMA_G).add(momentoVariavelKNm.multiply(GAMMA_Q));
    BigDecimal utilizacao =
        momentoResistenteKNm.signum() == 0
            ? BigDecimal.ZERO
            : momentoCalculoKNm.divide(momentoResistenteKNm, ESCALA, RoundingMode.HALF_UP);
    return new Resultado(
        "CALCULADO_COMPARAVEL",
        "PERFIL_INTERNO_PROPOSTO_C14",
        moduloResistenteM3,
        fmdMPa,
        momentoCalculoKNm,
        momentoResistenteKNm,
        utilizacao,
        momentoCalculoKNm.compareTo(momentoResistenteKNm) <= 0,
        vaoM == null ? null : equivalenteTotalKN(momentoCalculoKNm, vaoM),
        vaoM == null ? null : equivalenteTotalKN(momentoResistenteKNm, vaoM),
        "ABNT NBR 7190-1:2022, 5.8.3–5.8.5, 6.3.4 e Tabela 3; ABNT NBR 8681:2003, versão corrigida 2004, Tabela 5.",
        "Perfil proposto, nao observado: classe estrutural C14; umidade 4; carregamento de longa duracao. "
            + "Combinacao normal didatica: Md = 1.3 * MG,k + 1.4 * MQ,k. "
            + "Comparacao somente da resistencia a flexao da secao; estabilidade lateral, flecha, cisalhamento, ligacoes e condicao real da madeira nao avaliados.");
  }

  private static void validarPositivo(BigDecimal valor, String nome) {
    if (valor == null || valor.signum() <= 0)
      throw new IllegalArgumentException(nome + " deve ser positivo");
  }

  private static void validarNaoNegativo(BigDecimal valor, String nome) {
    if (valor == null || valor.signum() < 0)
      throw new IllegalArgumentException(nome + " deve ser não negativo");
  }

  private static BigDecimal equivalenteTotalKN(BigDecimal momentoKNm, BigDecimal vaoM) {
    if (vaoM.signum() <= 0) throw new IllegalArgumentException("Vão deve ser positivo");
    return momentoKNm.multiply(new BigDecimal("8")).divide(vaoM, ESCALA, RoundingMode.HALF_UP);
  }

  public record Resultado(
      String estado,
      String perfil,
      BigDecimal moduloResistenteM3,
      BigDecimal resistenciaCalculoMPa,
      BigDecimal momentoSolicitanteKNm,
      BigDecimal momentoResistenteKNm,
      BigDecimal indiceUtilizacao,
      boolean secaoAtende,
      BigDecimal cargaSolicitanteEquivalenteKN,
      BigDecimal limiteCargaEquivalenteKN,
      String fonte,
      String limitacoes) {}
}
