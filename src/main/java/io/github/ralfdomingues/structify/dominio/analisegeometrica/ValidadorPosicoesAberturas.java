package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;
import java.util.List;

/** Valida posição individual e afastamentos dos limites da parede. */
final class ValidadorPosicoesAberturas {
  void validar(
      Parede parede, List<Abertura> posicionadas, boolean possuiElementosLocaisDeAlvenaria) {
    for (Abertura abertura : posicionadas) {
      BigDecimal afastamento = afastamentoAplicavel(abertura, possuiElementosLocaisDeAlvenaria);
      if (abertura.quantidade() != 1) {
        throw new AnaliseGeometricaInvalidaException(
            "Aberturas posicionadas devem ser enviadas como instâncias individuais");
      }
      if (abertura.tipo() == TipoAbertura.JANELA && abertura.distanciaPiso() == null) {
        throw new AnaliseGeometricaInvalidaException(
            "A distância da janela ao piso é obrigatória para analisar sua posição");
      }
      BigDecimal baseMinima = abertura.tipo() == TipoAbertura.PORTA ? BigDecimal.ZERO : afastamento;
      if (abertura.topo()
          .compareTo(
              parede.altura().subtract(PoliticaPosicionamentoAberturas.ALTURA_MINIMA_ACIMA_ABERTURA))
          > 0) {
        throw new AnaliseGeometricaInvalidaException(
            "A abertura deve manter pelo menos 20 cm de parede acima do v\u00e3o");
      }
      if (abertura.inicioHorizontal().compareTo(afastamento) < 0
          || abertura.fimHorizontal().compareTo(parede.comprimento().subtract(afastamento)) > 0
          || abertura.base().compareTo(baseMinima) < 0
          || abertura.topo().compareTo(parede.altura().subtract(afastamento)) > 0) {
        throw new AnaliseGeometricaInvalidaException(
            afastamento.signum() == 0
                ? "A abertura deve permanecer dentro da parede; a zona de verga ou contraverga será avaliada separadamente"
                : "A abertura deve manter 5 cm das laterais e do topo da parede; janelas também devem manter 5 cm do piso");
      }
    }
  }

  private BigDecimal afastamentoAplicavel(
      Abertura abertura, boolean possuiElementosLocaisDeAlvenaria) {
    return possuiElementosLocaisDeAlvenaria
            && abertura.largura().compareTo(new BigDecimal("1.50")) <= 0
        ? BigDecimal.ZERO
        : PoliticaPosicionamentoAberturas.AFASTAMENTO_OPERACIONAL;
  }
}
