package io.github.ralfdomingues.structify.api.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.madeira.AnaliseCasaAraucaria;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import io.github.ralfdomingues.structify.service.analisegeometrica.ComandoAnaliseGeometrica;
import java.math.BigDecimal;

/** Converte o contrato HTTP validado em dados do caso de uso. */
public final class MapeadorAnaliseGeometricaRequest {
  public ComandoAnaliseGeometrica paraComando(AnaliseGeometricaRequest request) {
    boolean madeira = "TABUA_E_MATA_JUNTA".equals(request.codigoMaterial());
    if (madeira && (request.viga() != null || request.pilar() != null)) {
      throw new AnaliseGeometricaInvalidaException(
          "A Casa de Araucária não pode ser combinada com estrutura de concreto");
    }
    if (!madeira && request.estruturaMadeira() != null) {
      throw new AnaliseGeometricaInvalidaException(
          "Estrutura de madeira exige o cenário Casa de Araucária");
    }
    if (request.estruturaMadeira() != null && (request.viga() != null || request.pilar() != null)) {
      throw new AnaliseGeometricaInvalidaException(
          "Escolha estrutura de madeira ou estrutura de concreto; não combine as duas na mesma análise");
    }
    if (request.viga() == null && request.pilar() != null) {
      throw new AnaliseGeometricaInvalidaException("O pilar exige os dados completos da viga");
    }

    EntradaViga viga = null;
    if (request.viga() != null) {
      viga =
          new EntradaViga(
              request.viga().largura(),
              request.viga().fck() == null ? BigDecimal.valueOf(25) : request.viga().fck(),
              request.viga().cargaLajePorArea(),
              request.viga().areaInfluenciaLaje(),
              request.viga().vaoLaje(),
              request.viga().espessuraLaje(),
              request.viga().tipoUsoLaje(),
              request.viga().sobrecargaPersonalizadaLaje(),
              request.viga().cargaAdicionalLinear(),
              request.viga().naturezaCargaAdicional());
    }

    EntradaPilar pilar =
        request.pilar() == null
            ? null
            : new EntradaPilar(
                request.pilar().alturaLivre(), null, request.pilar().menorDimensao());
    var configuracaoMadeira =
        request.estruturaMadeira() == null
            ? null
            : new ComandoAnaliseGeometrica.ConfiguracaoCasaAraucaria(
                request.estruturaMadeira().larguraPilar(),
                request.estruturaMadeira().pisoSuperior() == null
                    ? null
                    : new AnaliseCasaAraucaria.EntradaPiso(
                        request.estruturaMadeira().pisoSuperior().profundidade(),
                        request.estruturaMadeira().pisoSuperior().espessura(),
                        request.estruturaMadeira().pisoSuperior().tipoUso(),
                        request.estruturaMadeira().pisoSuperior().sobrecargaPersonalizada(),
                        request.estruturaMadeira().pisoSuperior().apoiosIntermediarios()),
                request.estruturaMadeira().cargaPisoCompartilhadoPermanente(),
                request.estruturaMadeira().cargaPisoCompartilhadoVariavel());

    return new ComandoAnaliseGeometrica(
        request.comprimento(),
        request.altura(),
        request.espessura(),
        request.codigoMaterial(),
        request.aberturasNormalizadas().stream().map(AberturaRequest::paraDominio).toList(),
        viga,
        pilar,
        configuracaoMadeira,
        request.posicoesApoiosIntermediarios());
  }
}
