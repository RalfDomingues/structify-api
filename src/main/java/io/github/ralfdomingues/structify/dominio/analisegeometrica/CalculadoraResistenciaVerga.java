package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;

/** Perfil interno fixo para comparar a carga da verga com a flexão resistente da seção. */
public final class CalculadoraResistenciaVerga {
  private final CalculadorSecaoVergaConcreto calculadorSecao = new CalculadorSecaoVergaConcreto();
  private final CalculadoraResistenciaContraverga calculadoraContraverga =
      new CalculadoraResistenciaContraverga(calculadorSecao);

  /**
   * Envoltória didática: a peça vence o vão entre as laterais quando se ignora o apoio inferior.
   */
  public ResultadoLimiteCarga calcularContraverga(
      BigDecimal vaoLivreM, BigDecimal larguraM, BigDecimal alturaM) {
    return calculadoraContraverga.calcular(vaoLivreM, larguraM, alturaM);
  }

  public ResultadoLimiteCarga calcular(
      BigDecimal vaoLivreM,
      BigDecimal larguraM,
      BigDecimal alturaM,
      BigDecimal cargaAlvenariaCaracteristicaKN) {
    return calculadorSecao.calcular(vaoLivreM, larguraM, alturaM, cargaAlvenariaCaracteristicaKN);
  }
}
