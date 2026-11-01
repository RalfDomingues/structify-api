package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ValidadorReservaVerticalLaje;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.GeometriaMadeira;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.material.MaterialNaoEncontradoException;
import io.github.ralfdomingues.structify.dominio.material.SistemaConstrutivo;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import java.math.BigDecimal;
import java.util.List;

/** Valida coerência entre geometria, material e elementos estruturais solicitados. */
final class ValidadorEntradaAnaliseGeometrica {
  private final ValidadorReservaVerticalLaje validadorReservaVerticalLaje =
      new ValidadorReservaVerticalLaje();

  Material validar(
      Parede parede,
      BigDecimal altura,
      String codigoMaterial,
      List<Abertura> aberturas,
      EntradaViga entradaViga,
      EntradaPilar entradaPilar) {
    Material material =
        Material.buscarPorCodigo(codigoMaterial)
            .orElseThrow(() -> new MaterialNaoEncontradoException(codigoMaterial));
    if (material == Material.TABUA_E_MATA_JUNTA && (entradaViga != null || entradaPilar != null)) {
      throw new AnaliseGeometricaInvalidaException(
          "A Casa de Araucária não pode ser combinada com estrutura de concreto");
    }
    BigDecimal dimensaoPilar =
        entradaPilar == null ? null : DimensaoPilarAdotada.obter(entradaPilar);
    if (dimensaoPilar != null
        && dimensaoPilar.multiply(BigDecimal.valueOf(2)).compareTo(parede.comprimento()) > 0) {
      throw new AnaliseGeometricaInvalidaException(
          "A parede deve comportar integralmente os dois pilares extremos dentro do comprimento informado");
    }
    if (entradaPilar != null && entradaViga == null) {
      throw new AnaliseGeometricaInvalidaException(
          "O pilar exige uma viga calculada para fornecer sua reação de apoio");
    }
    boolean alvenaria = material.sistemaConstrutivo() == SistemaConstrutivo.ALVENARIA;
    parede.validarEncaixeAberturas(aberturas, alvenaria);
    if (material == Material.TABUA_E_MATA_JUNTA)
      GeometriaMadeira.validarVaosResolvidos(parede, aberturas);
    validadorReservaVerticalLaje.validar(
        altura, entradaViga == null ? null : entradaViga.espessuraLaje(), aberturas, alvenaria);
    return material;
  }
}
