package io.github.ralfdomingues.structify.dominio.madeira;

import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.RegraDistribuicaoPaineis;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Define os eixos dos painéis e reparte cargas de parede proporcionalmente aos seus comprimentos. */
final class DistribuidorPaineisCasaAraucaria {
	private final RegraDistribuicaoPaineis regraDistribuicao = new RegraDistribuicaoPaineis();

	List<BigDecimal> eixos(BigDecimal comprimento, boolean incluirEsteiosIntermediarios) {
		int quantidade = incluirEsteiosIntermediarios
			? regraDistribuicao.calcularQuantidadePaineis(comprimento) : 1;
		BigDecimal vao = comprimento.divide(BigDecimal.valueOf(quantidade), 8, RoundingMode.HALF_UP);
		List<BigDecimal> eixos = new ArrayList<>();
		for (int indice = 0; indice <= quantidade; indice++) {
			eixos.add(indice == quantidade ? comprimento : vao.multiply(BigDecimal.valueOf(indice)));
		}
		return eixos;
	}

	List<BigDecimal> cargasPorPainel(List<BigDecimal> eixos, BigDecimal comprimento,
		BigDecimal cargaParede) {
		List<BigDecimal> cargas = new ArrayList<>();
		for (int indice = 1; indice < eixos.size(); indice++) {
			cargas.add(cargaParede.multiply(eixos.get(indice).subtract(eixos.get(indice - 1)))
				.divide(comprimento, 12, RoundingMode.HALF_UP));
		}
		return cargas;
	}
}
