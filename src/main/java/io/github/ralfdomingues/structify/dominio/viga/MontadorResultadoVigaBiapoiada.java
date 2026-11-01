package io.github.ralfdomingues.structify.dominio.viga;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga;
import java.math.BigDecimal;
import java.util.List;

/** Monta o resultado público e as memórias da viga biapoiada já calculada. */
final class MontadorResultadoVigaBiapoiada {
  ResultadoViga montar(
      EntradaViga entrada,
      BigDecimal vao,
      BigDecimal alturaSemArredondamento,
      BigDecimal alturaAdotada,
      List<ParcelaCargaViga> parcelas,
      BigDecimal cargaTotal,
      BigDecimal momento,
      BigDecimal cortante,
      String avisoCargaLaje,
      CalculadoraResistenciaFlexaoConcreto.Resultado resistencia,
      ResultadoLimiteCarga limiteCargaLaje) {
    return new ResultadoViga(
        "VIGA-GEO-001",
        "VIGA-CARGA-001",
        vao,
        entrada.largura(),
        alturaSemArredondamento,
        alturaAdotada,
        entrada.fck(),
        List.copyOf(parcelas),
        cargaTotal,
        momento,
        cortante,
        cortante,
        cortante,
        avisoCargaLaje,
        "NAO_VERIFICADO",
        "h = vão / 10, arredondada para o próximo múltiplo de 0,05 m; "
            + "q_total,k = soma das parcelas; M_k = q_total,k x L² / 8; V_k = R_A,k = R_B,k = q_total,k x L / 2",
        "Melo (2013), p. 28-38; ABNT NBR 6118:2023, 13.2.2; ABNT NBR 6120:2019, 5.2, 5.3 e Tabela 1",
        "Estimativa preliminar para um único tramo biapoiado com cargas uniformemente distribuídas. "
            + "A armadura inferior é uma proposta interna para comparação de seção; não representa armadura executada nem verifica a peça/conjunto.",
        resistencia,
        limiteCargaLaje);
  }
}
