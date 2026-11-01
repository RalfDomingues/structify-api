package io.github.ralfdomingues.structify.dominio.estimativa.consolidacao;

import io.github.ralfdomingues.structify.dominio.estimativa.ParcelaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.VolumeGeometricoSemComposicao;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import java.math.BigDecimal;
import java.util.List;

/** Aplica a composição de concreto C25 aos volumes estruturais calculados. */
final class AdicionadorConcretoEstrutural {
  private static final BigDecimal LITROS_POR_METRO_CUBICO = new BigDecimal("1000");
  private static final BigDecimal COEFICIENTE_C25 = new BigDecimal("1.103");
  private static final String FONTE =
      "CAIXA/SINAPI, Caderno Técnico Concretagem para Estruturas de Concreto Armado, composições para pilares, vigas e lajes C25: insumo concreto usinado bombeável C25, coeficiente 1,103 m³/m³; perdas incorporadas e sobras de 10,3%.";

  boolean adicionar(
      List<VolumeGeometricoSemComposicao> volumes,
      EntradaViga entrada,
      AcumuladorParcelasMateriais acumulador) {
    boolean composicaoC25 =
        entrada != null
            && entrada.fck() != null
            && entrada.fck().compareTo(new BigDecimal("25")) == 0;
    if (!composicaoC25) return false;
    for (VolumeGeometricoSemComposicao volume : volumes) {
      BigDecimal volumeConcreto = volume.volume().multiply(COEFICIENTE_C25);
      BigDecimal quantidadeLitros = volumeConcreto.multiply(LITROS_POR_METRO_CUBICO);
      acumulador.adicionar(
          "Concreto usinado bombeável C25",
          "L",
          new ParcelaMaterial(
              volume.elemento(),
              quantidadeLitros,
              volume.memoriaCalculo()
                  + " Volume geométrico "
                  + volume.volume()
                  + " m³ × 1,103 m³/m³ = "
                  + volumeConcreto
                  + " m³ de concreto C25 × 1000 L/m³ = "
                  + quantidadeLitros
                  + " L.",
              FONTE,
              "10,3% de perdas incorporadas e sobras já no coeficiente SINAPI; sem acréscimo adicional."));
    }
    return true;
  }
}
