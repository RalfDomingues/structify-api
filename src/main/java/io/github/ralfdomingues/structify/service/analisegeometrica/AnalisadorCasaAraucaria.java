package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.GeometriaMadeira;
import io.github.ralfdomingues.structify.dominio.madeira.AnaliseCasaAraucaria;
import io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.material.MaterialNaoEncontradoException;
import java.math.BigDecimal;
import java.util.List;

/** Valida a entrada e coordena somente o cálculo específico da Casa de Araucária. */
final class AnalisadorCasaAraucaria {
  private final AnaliseCasaAraucaria analise = new AnaliseCasaAraucaria();

  ResultadoCasaAraucaria analisar(
      BigDecimal comprimento,
      BigDecimal altura,
      BigDecimal espessura,
      String codigoMaterial,
      List<Abertura> aberturas,
      BigDecimal larguraPilar,
      boolean incluirEsteiosIntermediarios,
      AnaliseCasaAraucaria.EntradaPiso piso,
      BigDecimal cargaPermanente,
      BigDecimal cargaVariavel,
      List<BigDecimal> apoiosIntermediarios) {
    if (Material.buscarPorCodigo(codigoMaterial)
            .orElseThrow(() -> new MaterialNaoEncontradoException(codigoMaterial))
        != Material.TABUA_E_MATA_JUNTA) {
      throw new AnaliseGeometricaInvalidaException(
          "Estrutura de madeira exige vedação de tábuas e mata-juntas");
    }
    Parede parede = new Parede(comprimento, altura, espessura);
    parede.validarEncaixeAberturas(aberturas, false);
    GeometriaMadeira.validarVaosResolvidos(parede, aberturas);
    return analise.calcular(
        parede,
        aberturas,
        larguraPilar,
        incluirEsteiosIntermediarios,
        piso,
        cargaPermanente,
        cargaVariavel,
        apoiosIntermediarios);
  }
}
