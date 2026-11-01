package io.github.ralfdomingues.structify.dominio.viga;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import java.math.BigDecimal;

/** Valida identidade, dimensão e continuidade do perfil de carga de um tramo. */
final class ValidadorTramoCompartilhado {
  void validar(CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo entrada) {
    if (entrada == null || entrada.identificador() == null || entrada.identificador().isBlank())
      throw new AnaliseGeometricaInvalidaException("Identificador do tramo é obrigatório");
    if (entrada.comprimento() == null || entrada.comprimento().signum() <= 0)
      throw new AnaliseGeometricaInvalidaException("Comprimento do tramo deve ser positivo");
    if (entrada.trechos() == null || entrada.trechos().isEmpty())
      throw new AnaliseGeometricaInvalidaException("Informe o perfil de carga do tramo");
    BigDecimal proximaPosicao = BigDecimal.ZERO;
    for (CalculadoraSolicitacoesVigaCompartilhada.TrechoCarga trecho : entrada.trechos()) {
      if (trecho == null
          || trecho.inicio() == null
          || trecho.fim() == null
          || trecho.permanenteInicio() == null
          || trecho.permanenteFim() == null
          || trecho.variavelInicio() == null
          || trecho.variavelFim() == null)
        throw new AnaliseGeometricaInvalidaException(
            "Trechos de carga devem ter posições e ações completas");
      if (trecho.inicio().compareTo(proximaPosicao) != 0
          || trecho.fim().compareTo(trecho.inicio()) <= 0)
        throw new AnaliseGeometricaInvalidaException(
            "Trechos de carga devem ser contínuos, crescentes e sem sobreposição");
      if (trecho.permanenteInicio().signum() < 0
          || trecho.permanenteFim().signum() < 0
          || trecho.variavelInicio().signum() < 0
          || trecho.variavelFim().signum() < 0)
        throw new AnaliseGeometricaInvalidaException("Ações lineares não podem ser negativas");
      proximaPosicao = trecho.fim();
    }
    if (proximaPosicao.compareTo(entrada.comprimento()) != 0)
      throw new AnaliseGeometricaInvalidaException(
          "O perfil de carga deve cobrir todo o comprimento do tramo");
  }
}
