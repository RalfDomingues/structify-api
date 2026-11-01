package io.github.ralfdomingues.structify.dominio.viga;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Compara a carga de uma faixa de 1 m da laje com um perfil interno de flexao simples. */
public final class CalculadoraResistenciaLajeConcreto {
  private static final int ESCALA = 10;
  private final BuscadorArmaduraLajeConcreto buscadorArmadura = new BuscadorArmaduraLajeConcreto();

  public ResultadoLimiteCarga calcular(
      BigDecimal espessuraM,
      BigDecimal fckMPa,
      BigDecimal vaoM,
      BigDecimal pesoProprioKNM2,
      BigDecimal permanenteAdicionalKNM2,
      BigDecimal variavelKNM2) {
    validarPositivo(espessuraM, "Espessura");
    validarPositivo(fckMPa, "fck");
    validarPositivo(vaoM, "Vão da faixa");
    validarNaoNegativo(pesoProprioKNM2, "Peso próprio");
    validarNaoNegativo(permanenteAdicionalKNM2, "Carga permanente adicional");
    validarNaoNegativo(variavelKNM2, "Carga variável");
    if (!buscadorArmadura.fckAdmitido(fckMPa))
      return incompleto("O perfil foi delimitado às classes C20 a C50, em intervalos de 5 MPa.");
    BuscadorArmaduraLajeConcreto.Candidato escolhido = buscadorArmadura.buscar(espessuraM, fckMPa);
    if (escolhido == null)
      return incompleto("A faixa de 1 m não acomoda o perfil interno mínimo adotado.");

    BigDecimal qd =
        pesoProprioKNM2
            .multiply(new BigDecimal("1.35"))
            .add(permanenteAdicionalKNM2.multiply(new BigDecimal("1.50")))
            .add(variavelKNM2.multiply(new BigDecimal("1.50")));
    BigDecimal solicitante = qd.multiply(vaoM);
    BigDecimal limite =
        escolhido
            .momentoResistente()
            .multiply(new BigDecimal("8"))
            .divide(vaoM, ESCALA, RoundingMode.HALF_UP);
    return new ResultadoLimiteCarga(
        "CALCULADO_COMPARAVEL",
        solicitante,
        limite,
        limite.compareTo(solicitante) >= 0,
        "FAIXA_1M_C"
            + fckMPa.stripTrailingZeros().toPlainString()
            + "_CA50_Ø"
            + escolhido.diametro().stripTrailingZeros().toPlainString()
            + "_CADA_20CM",
        "ABNT NBR 6118:2023 + Emenda 1:2026, 17.2 e 19.3.3; ABNT NBR 8681:2003, versão corrigida 2004.",
        "Faixa didática de 1 m, unidirecional e biapoiada; armadura inferior CA-50 a cada 20 cm, escolhida pela armadura mínima e pela geometria, sem depender da carga aplicada. "
            + "Limite de flexão simples; não verifica punção, cortante, flecha, fissuração, armadura superior, continuidade, apoio ou segurança global.");
  }

  private ResultadoLimiteCarga incompleto(String motivo) {
    return new ResultadoLimiteCarga(
        "DADOS_INSUFICIENTES",
        null,
        null,
        false,
        "FAIXA_1M_LAJE_CA50_CADA_20CM",
        "ABNT NBR 6118:2023 + Emenda 1:2026, 17.2 e 19.3.3.",
        motivo);
  }

  private static void validarPositivo(BigDecimal valor, String nome) {
    if (valor == null || valor.signum() <= 0)
      throw new IllegalArgumentException(nome + " deve ser positivo");
  }

  private static void validarNaoNegativo(BigDecimal valor, String nome) {
    if (valor == null || valor.signum() < 0)
      throw new IllegalArgumentException(nome + " deve ser não negativo");
  }
}
