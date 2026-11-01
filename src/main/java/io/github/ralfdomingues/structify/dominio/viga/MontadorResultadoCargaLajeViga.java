package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Monta as parcelas explicativas da laje no formato consumido pela viga. */
final class MontadorResultadoCargaLajeViga {
  CalculadorCargaLajeViga.Resultado montar(PreparadorResultadoCargaLajeViga.Resultado preparacao) {
    List<ParcelaCargaViga> parcelas = new ArrayList<>();
    if (preparacao.pesoProprioLaje().signum() > 0)
      parcelas.add(
          new ParcelaCargaViga(
              "LAJE_PESO_PROPRIO",
              "Peso próprio da laje",
              preparacao.pesoProprioLinear(),
              "kN/m",
              "PERMANENTE",
              "q_G,laje,pp = espessura x 25 kN/m³ x área ligada à viga / vão"));
    if (preparacao.permanenteAdicionalLaje().signum() > 0)
      parcelas.add(
          new ParcelaCargaViga(
              "LAJE_PERMANENTE_ADICIONAL",
              "Carga permanente adicional da laje",
              preparacao.permanenteAdicionalLinear(),
              "kN/m",
              "PERMANENTE",
              "Carga permanente total informada menos o peso próprio calculado, quando disponível; multiplicada pela área ligada à viga / vão."));
    if (preparacao.sobrecargaUso().compareTo(BigDecimal.ZERO) > 0) {
      parcelas.add(
          new ParcelaCargaViga(
              "LAJE_SOBRECARGA",
              "Sobrecarga de uso da laje",
              preparacao.sobrecargaLinear(),
              "kN/m",
              "VARIAVEL",
              "q_Q,laje = sobrecarga de uso x área ligada à viga / vão; sobrecarga = "
                  + preparacao.sobrecargaUso()
                  + " kN/m²"));
    }
    return new CalculadorCargaLajeViga.Resultado(
        preparacao.cargaLinear(),
        preparacao.limiteCarga(),
        preparacao.aviso(),
        List.copyOf(parcelas));
  }
}
