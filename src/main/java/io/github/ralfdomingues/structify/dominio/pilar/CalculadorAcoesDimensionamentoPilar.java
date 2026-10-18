package io.github.ralfdomingues.structify.dominio.pilar;

import java.math.BigDecimal;
import java.util.List;

/** Aplica os coeficientes de cálculo às ações características que chegam ao pilar. */
final class CalculadorAcoesDimensionamentoPilar {
	private static final BigDecimal GAMMA_CONCRETO_MOLDADO_LOCAL = new BigDecimal("1.35");
	private static final BigDecimal GAMMA_ACAO_GERAL = new BigDecimal("1.50");

	Resultado calcular(List<AcaoCaracteristicaPilar> acoes) {
		var parcelas = acoes.stream().map(acao -> {
			BigDecimal gamma = acao.codigo().startsWith("PESO_PROPRIO_VIGA")
				? GAMMA_CONCRETO_MOLDADO_LOCAL : GAMMA_ACAO_GERAL;
			BigDecimal valorCalculo = acao.valorCaracteristico().multiply(gamma);
			return new ParcelaSolicitacaoPilar(acao.codigo(), acao.descricao(),
				acao.valorCaracteristico(), gamma, valorCalculo, "kN");
		}).toList();
		BigDecimal solicitacao = parcelas.stream().map(ParcelaSolicitacaoPilar::valorDeCalculo)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		return new Resultado(solicitacao, parcelas);
	}

	record Resultado(BigDecimal solicitacao, List<ParcelaSolicitacaoPilar> parcelas) { }
}
