package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Calcula reações, momento e cortante em um tramo com perfil linear por partes. */
final class CalculadoraTramoCompartilhado {
  private static final int ESCALA = 18;
  private static final BigDecimal DOIS = BigDecimal.valueOf(2);
  private static final BigDecimal TRES = BigDecimal.valueOf(3);
  private final BuscadorExtremosTramoCompartilhado buscadorExtremos =
      new BuscadorExtremosTramoCompartilhado();

  CalculadoraSolicitacoesVigaCompartilhada.Solicitacao calcular(
      BigDecimal vao, List<CargaTramoCompartilhado> cargas) {
    BigDecimal cargaTotal = BigDecimal.ZERO;
    BigDecimal primeiroMomento = BigDecimal.ZERO;
    for (CargaTramoCompartilhado carga : cargas) {
      BigDecimal extensao = carga.fim().subtract(carga.inicio());
      BigDecimal resultante =
          extensao
              .multiply(carga.qInicio().add(carga.qFim()))
              .divide(DOIS, ESCALA, RoundingMode.HALF_UP);
      cargaTotal = cargaTotal.add(resultante);
      BigDecimal momentoLocal =
          carga
              .inicio()
              .multiply(resultante)
              .add(
                  extensao
                      .pow(2)
                      .multiply(
                          carga
                              .qInicio()
                              .divide(DOIS, ESCALA, RoundingMode.HALF_UP)
                              .add(
                                  carga
                                      .qFim()
                                      .subtract(carga.qInicio())
                                      .divide(TRES, ESCALA, RoundingMode.HALF_UP))));
      primeiroMomento = primeiroMomento.add(momentoLocal);
    }
    BigDecimal reacaoB = primeiroMomento.divide(vao, ESCALA, RoundingMode.HALF_UP);
    BigDecimal reacaoA = cargaTotal.subtract(reacaoB);
    var extremos = buscadorExtremos.calcular(reacaoA, vao, cargas);
    return new CalculadoraSolicitacoesVigaCompartilhada.Solicitacao(
        cargaTotal,
        reacaoA,
        reacaoB,
        extremos.momentoMaximo().setScale(12, RoundingMode.HALF_UP),
        extremos.cortanteMaximo());
  }
}
