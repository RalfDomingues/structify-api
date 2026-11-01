package io.github.ralfdomingues.structify.api.viga;

import io.github.ralfdomingues.structify.dominio.viga.CalculadoraResistenciaFlexaoConcreto;
import io.github.ralfdomingues.structify.dominio.viga.CalculadoraSolicitacoesVigaCompartilhada;
import java.math.BigDecimal;
import java.util.List;

public record SolicitacoesVigasCompartilhadasResponse(List<TramoResponse> tramos) {
  public static SolicitacoesVigasCompartilhadasResponse de(
      List<CalculadoraSolicitacoesVigaCompartilhada.ResultadoTramo> resultados) {
    return new SolicitacoesVigasCompartilhadasResponse(
        resultados.stream().map(TramoResponse::de).toList());
  }

  public record TramoResponse(
      String identificador,
      SolicitacaoResponse permanente,
      SolicitacaoResponse variavel,
      SolicitacaoResponse total,
      ResistenciaFlexaoResponse resistenciaFlexao) {
    static TramoResponse de(CalculadoraSolicitacoesVigaCompartilhada.ResultadoTramo resultado) {
      return new TramoResponse(
          resultado.identificador(),
          SolicitacaoResponse.de(resultado.permanente()),
          SolicitacaoResponse.de(resultado.variavel()),
          SolicitacaoResponse.de(resultado.total()),
          ResistenciaFlexaoResponse.de(resultado.resistenciaFlexao()));
    }
  }

  public record ResistenciaFlexaoResponse(
      String versaoMetodo,
      String estado,
      String perfil,
      BigDecimal momentoSolicitanteKNm,
      BigDecimal momentoResistenteKNm,
      BigDecimal areaAcoMm2,
      BigDecimal diametroBarrasMm,
      Integer quantidadeBarras,
      Integer camadas,
      BigDecimal profundidadeEfetivaMm,
      BigDecimal fcdMPa,
      BigDecimal fydMPa,
      BigDecimal areaMinimaMm2,
      BigDecimal profundidadeLinhaNeutraMm,
      boolean secaoAtende,
      BigDecimal cargaSolicitanteEquivalenteKN,
      BigDecimal limiteCargaEquivalenteKN,
      String fonte,
      String limitacoes) {
    static ResistenciaFlexaoResponse de(CalculadoraResistenciaFlexaoConcreto.Resultado r) {
      return new ResistenciaFlexaoResponse(
          "CA50_MD_DUAS_CAMADAS_1",
          r.estado(),
          r.perfil(),
          r.momentoSolicitanteKNm(),
          r.momentoResistenteKNm(),
          r.areaAcoMm2(),
          r.diametroBarrasMm(),
          r.quantidadeBarras(),
          r.camadas(),
          r.profundidadeEfetivaMm(),
          r.fcdMPa(),
          r.fydMPa(),
          r.areaMinimaMm2(),
          r.profundidadeLinhaNeutraMm(),
          r.secaoAtende(),
          r.cargaSolicitanteEquivalenteKN(),
          r.limiteCargaEquivalenteKN(),
          r.fonte(),
          r.limitacoes());
    }
  }

  public record SolicitacaoResponse(
      BigDecimal cargaTotal,
      BigDecimal reacaoA,
      BigDecimal reacaoB,
      BigDecimal momentoMaximo,
      BigDecimal cortanteMaximo) {
    static SolicitacaoResponse de(CalculadoraSolicitacoesVigaCompartilhada.Solicitacao resultado) {
      return new SolicitacaoResponse(
          resultado.cargaTotal(),
          resultado.reacaoA(),
          resultado.reacaoB(),
          resultado.momentoMaximo(),
          resultado.cortanteMaximo());
    }
  }
}
