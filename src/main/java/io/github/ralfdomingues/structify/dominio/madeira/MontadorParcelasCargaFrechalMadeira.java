package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Converte reações do piso superior em parcelas distribuídas para os frechais. */
final class MontadorParcelasCargaFrechalMadeira {
  List<CalculadoraVigaMadeira.ParcelaCarga> montar(
      BigDecimal comprimento,
      BigDecimal reacaoPermanente,
      BigDecimal reacaoVariavel,
      boolean naturezaSeparada) {
    List<CalculadoraVigaMadeira.ParcelaCarga> parcelas = new ArrayList<>();
    if (naturezaSeparada) {
      if (reacaoPermanente.signum() > 0)
        parcelas.add(
            new CalculadoraVigaMadeira.ParcelaCarga(
                "PISO_SUPERIOR_G",
                "Parcela permanente do piso superior",
                reacaoPermanente.divide(comprimento, 12, RoundingMode.HALF_UP),
                "PERMANENTE",
                "q equivalente = parcela permanente atribuída ao painel / vão do frechal"));
      if (reacaoVariavel.signum() > 0)
        parcelas.add(
            new CalculadoraVigaMadeira.ParcelaCarga(
                "PISO_SUPERIOR_Q",
                "Parcela variável do piso superior",
                reacaoVariavel.divide(comprimento, 12, RoundingMode.HALF_UP),
                "VARIAVEL",
                "q equivalente = parcela variável atribuída ao painel / vão do frechal"));
    } else if (reacaoPermanente.signum() > 0) {
      parcelas.add(
          new CalculadoraVigaMadeira.ParcelaCarga(
              "PISO_SUPERIOR",
              "Reações dos barrotes superiores",
              reacaoPermanente.divide(comprimento, 12, RoundingMode.HALF_UP),
              "PERMANENTE_E_VARIAVEL",
              "q equivalente = soma das reações dos barrotes no painel / vão do frechal"));
    }
    return List.copyOf(parcelas);
  }
}
