package io.github.ralfdomingues.structify.api.viga;

import io.github.ralfdomingues.structify.dominio.viga.CalculadoraSolicitacoesVigaCompartilhada;
import java.math.BigDecimal;
import java.util.List;

public record SolicitacoesVigasCompartilhadasResponse(List<TramoResponse> tramos) {
	public static SolicitacoesVigasCompartilhadasResponse de(
		List<CalculadoraSolicitacoesVigaCompartilhada.ResultadoTramo> resultados) {
		return new SolicitacoesVigasCompartilhadasResponse(resultados.stream().map(TramoResponse::de).toList());
	}

	public record TramoResponse(String identificador, SolicitacaoResponse permanente,
		SolicitacaoResponse variavel, SolicitacaoResponse total) {
		static TramoResponse de(CalculadoraSolicitacoesVigaCompartilhada.ResultadoTramo resultado) {
			return new TramoResponse(resultado.identificador(), SolicitacaoResponse.de(resultado.permanente()),
				SolicitacaoResponse.de(resultado.variavel()), SolicitacaoResponse.de(resultado.total()));
		}
	}

	public record SolicitacaoResponse(BigDecimal cargaTotal, BigDecimal reacaoA, BigDecimal reacaoB,
		BigDecimal momentoMaximo, BigDecimal cortanteMaximo) {
		static SolicitacaoResponse de(CalculadoraSolicitacoesVigaCompartilhada.Solicitacao resultado) {
			return new SolicitacaoResponse(resultado.cargaTotal(), resultado.reacaoA(), resultado.reacaoB(),
				resultado.momentoMaximo(), resultado.cortanteMaximo());
		}
	}
}
