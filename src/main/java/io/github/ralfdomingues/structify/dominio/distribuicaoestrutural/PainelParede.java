package io.github.ralfdomingues.structify.dominio.distribuicaoestrutural;

import io.github.ralfdomingues.structify.dominio.viga.ResultadoViga;
import java.math.BigDecimal;

public record PainelParede(
	int indice,
	BigDecimal inicio,
	BigDecimal fim,
	BigDecimal comprimento,
	ResultadoViga resultadoViga,
	io.github.ralfdomingues.structify.dominio.estimativa.ResultadoVedacaoMadeiraPainel resultadoVedacaoMadeira,
	BigDecimal inicioVedacao,
	BigDecimal fimVedacao,
	BigDecimal comprimentoVedacao
) {
	public PainelParede(int indice, java.math.BigDecimal inicio, java.math.BigDecimal fim,
		java.math.BigDecimal comprimento, ResultadoViga resultadoViga) {
		this(indice, inicio, fim, comprimento, resultadoViga, null, inicio, fim, comprimento);
	}

	public PainelParede(int indice, BigDecimal inicio, BigDecimal fim, BigDecimal comprimento,
		ResultadoViga resultadoViga,
		io.github.ralfdomingues.structify.dominio.estimativa.ResultadoVedacaoMadeiraPainel resultadoVedacaoMadeira) {
		this(indice, inicio, fim, comprimento, resultadoViga, resultadoVedacaoMadeira,
			inicio, fim, comprimento);
	}
}
