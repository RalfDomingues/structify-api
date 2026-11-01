package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Monta o resultado público da verificação à flexão a partir da seção e armadura selecionadas. */
final class MontadorResultadoFlexaoConcreto {
  private static final int ESCALA = 8;

  CalculadoraResistenciaFlexaoConcreto.Resultado montar(
      BigDecimal md,
      BigDecimal vao,
      BigDecimal fcd,
      BigDecimal fyd,
      BigDecimal asMin,
      BuscadorArmaduraFlexaoConcreto.Candidato candidato) {
    return new CalculadoraResistenciaFlexaoConcreto.Resultado(
        "CALCULADO_COMPARAVEL",
        "PERFIL_PROPOSTO_CA50_CAAII",
        md,
        candidato.momentoResistente(),
        candidato.area(),
        candidato.diametro(),
        candidato.quantidade(),
        candidato.camadas(),
        candidato.profundidadeEfetiva(),
        fcd,
        fyd,
        asMin,
        candidato.neutralAxis(),
        candidato.momentoResistente().compareTo(md) >= 0,
        vao == null ? null : equivalenteTotalKN(md, vao),
        vao == null ? null : equivalenteTotalKN(candidato.momentoResistente(), vao),
        "ABNT NBR 6118:2023 + Emenda 1:2026, 17.2.1–17.2.2, 17.3.5.2.1, Tabela 17.3 e Tabela 7.2; ABNT NBR 8681:2003, versão corrigida 2004, Tabelas 1 e 4.",
        "Armadura inferior proposta pelo sistema: CA-50; cobrimento 30 mm (CAA II); estribo 6,3 mm; agregado 19 mm. "
            + "Busca preliminar limitada a duas camadas inferiores; casos que exigem mais camadas pedem revisão da seção. "
            + "Espacamentos minimos entre barras: horizontal max(20 mm, diametro, 1,2 x agregado); vertical max(20 mm, diametro, 0,5 x agregado). "
            + "Combinação normal adotada: peso próprio estrutural 1,35; outras ações permanentes 1,50; variáveis 1,50. "
            + "Verifica seção retangular em flexão simples; nao representa armadura instalada e nao verifica cortante, ancoragem, fissuração, flecha, estabilidade ou segurança global.");
  }

  CalculadoraResistenciaFlexaoConcreto.Resultado incompleto(String motivo) {
    return new CalculadoraResistenciaFlexaoConcreto.Resultado(
        "DADOS_INSUFICIENTES",
        "PERFIL_PROPOSTO_CA50_CAAII",
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        false,
        null,
        null,
        "ABNT NBR 6118:2023 + Emenda 1:2026, perfil interno de flexão.",
        motivo);
  }

  private static BigDecimal equivalenteTotalKN(BigDecimal momentoKNm, BigDecimal vaoM) {
    if (vaoM.signum() <= 0) throw new IllegalArgumentException("Vão deve ser positivo");
    return momentoKNm.multiply(new BigDecimal("8")).divide(vaoM, ESCALA, RoundingMode.HALF_UP);
  }
}
