package io.github.ralfdomingues.structify.dominio.viga;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;

/** Valida consistência das entradas de laje e das cargas adicionais ligadas à viga. */
final class ValidadorEntradaLajeViga {
  void validar(EntradaViga entrada) {
    boolean possuiArea = entrada.areaInfluenciaLaje() != null;
    boolean podeCalcular = entrada.cargaLajePorArea() != null || entrada.espessuraLaje() != null;
    if (possuiArea != podeCalcular) {
      throw new AnaliseGeometricaInvalidaException(
          "A área ligada à viga deve ser informada com a espessura ou a carga conhecida da laje");
    }
    if (entrada.tipoUsoLaje() != null
        && !"PERSONALIZADO".equals(entrada.tipoUsoLaje())
        && !SobrecargasUsoLaje.reconhecida(entrada.tipoUsoLaje())) {
      throw new AnaliseGeometricaInvalidaException("Tipo de uso da laje não reconhecido");
    }
    if ("PERSONALIZADO".equals(entrada.tipoUsoLaje())
        && entrada.sobrecargaPersonalizadaLaje() == null)
      throw new AnaliseGeometricaInvalidaException("Informe a sobrecarga personalizada da laje");
    if (entrada.cargaAdicionalLinear() != null
        && !"PERMANENTE".equals(entrada.naturezaCargaAdicional())
        && !"VARIAVEL".equals(entrada.naturezaCargaAdicional()))
      throw new AnaliseGeometricaInvalidaException(
          "Informe se a outra carga distribuída é fixa ou variável");
  }
}
