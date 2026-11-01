package io.github.ralfdomingues.structify.dominio.viga;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga;
import java.math.BigDecimal;
import java.util.List;

/** Valida a entrada da laje e converte suas ações em cargas lineares para a viga. */
final class CalculadorCargaLajeViga {
  private final ValidadorEntradaLajeViga validadorEntrada = new ValidadorEntradaLajeViga();
  private final PreparadorResultadoCargaLajeViga preparador =
      new PreparadorResultadoCargaLajeViga();
  private final MontadorResultadoCargaLajeViga montador = new MontadorResultadoCargaLajeViga();

  void validar(EntradaViga entrada) {
    validadorEntrada.validar(entrada);
  }

  Resultado calcular(EntradaViga entrada, BigDecimal vao) {
    if (entrada.areaInfluenciaLaje() == null)
      return new Resultado(BigDecimal.ZERO, null, null, List.of());
    var preparacao = preparador.preparar(entrada, vao);
    return montador.montar(preparacao);
  }

  record Resultado(
      BigDecimal cargaLinear,
      ResultadoLimiteCarga limiteCarga,
      String aviso,
      List<ParcelaCargaViga> parcelas) {}
}
