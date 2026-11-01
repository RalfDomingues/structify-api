package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Compõe as parcelas linearmente distribuídas que atuam no tramo da viga. */
final class CalculadorParcelasCargaViga {
  private static final BigDecimal PESO_ESPECIFICO_CONCRETO_ARMADO = new BigDecimal("25");

  Resultado calcular(
      EntradaViga entrada,
      BigDecimal alturaAdotada,
      BigDecimal acaoLinearParede,
      CalculadorCargaLajeViga.Resultado cargaLaje) {
    BigDecimal pesoProprio =
        entrada.largura().multiply(alturaAdotada).multiply(PESO_ESPECIFICO_CONCRETO_ARMADO);
    List<ParcelaCargaViga> parcelas = new ArrayList<>();
    parcelas.add(
        new ParcelaCargaViga(
            "PESO_PROPRIO_VIGA",
            "Peso próprio da viga",
            pesoProprio,
            "kN/m",
            "PERMANENTE",
            "q_pp = largura x altura adotada x 25 kN/m³"));
    parcelas.add(
        new ParcelaCargaViga(
            "PAREDE",
            "Peso próprio da vedação",
            acaoLinearParede,
            "kN/m",
            "PERMANENTE",
            "q_PAR fornecida pela análise da parede"));
    parcelas.addAll(cargaLaje.parcelas());
    BigDecimal cargaAdicional =
        entrada.cargaAdicionalLinear() == null ? BigDecimal.ZERO : entrada.cargaAdicionalLinear();
    if (entrada.cargaAdicionalLinear() != null) {
      parcelas.add(
          new ParcelaCargaViga(
              "ADICIONAL",
              "Outra carga distribuída ("
                  + ("PERMANENTE".equals(entrada.naturezaCargaAdicional()) ? "fixa" : "variável")
                  + ")",
              cargaAdicional,
              "kN/m",
              entrada.naturezaCargaAdicional(),
              "valor característico linear informado pelo usuário; natureza: "
                  + entrada.naturezaCargaAdicional()));
    }
    BigDecimal cargaTotal =
        pesoProprio.add(acaoLinearParede).add(cargaLaje.cargaLinear()).add(cargaAdicional);
    return new Resultado(pesoProprio, cargaTotal, List.copyOf(parcelas));
  }

  record Resultado(
      BigDecimal pesoProprio, BigDecimal cargaTotal, List<ParcelaCargaViga> parcelas) {}
}
