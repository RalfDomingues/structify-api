package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Monta vigas e pilares do inventário na ordem usada pelas análises estruturais. */
final class MontadorPecasInventarioMadeira {
	List<InventarioEstruturaMadeira.Peca> montar(List<BigDecimal> eixos, BigDecimal altura,
		InventarioEstruturaMadeira.Parametros parametros) {
		int quantidadePaineis = eixos.size() - 1;
		List<InventarioEstruturaMadeira.Peca> pecas = new ArrayList<>();
		for (int indice = 0; indice < quantidadePaineis; indice++) {
			BigDecimal inicio = eixos.get(indice);
			BigDecimal fim = eixos.get(indice + 1);
			pecas.add(criarViga(InventarioEstruturaMadeira.TipoPeca.BALDRAME, indice + 1,
				inicio, fim, parametros));
			pecas.add(criarViga(InventarioEstruturaMadeira.TipoPeca.FRECHAL, indice + 1,
				inicio, fim, parametros));
		}
		for (int indice = 0; indice <= quantidadePaineis; indice++) {
			BigDecimal eixo = eixos.get(indice);
			BigDecimal volume = altura.multiply(parametros.larguraPilar()).multiply(parametros.profundidadePilar());
			pecas.add(new InventarioEstruturaMadeira.Peca(InventarioEstruturaMadeira.TipoPeca.PILAR,
				indice + 1, eixo, eixo, BigDecimal.ZERO, altura, parametros.larguraPilar(),
				parametros.profundidadePilar(), volume, volume.multiply(parametros.pesoEspecifico())));
		}
		return List.copyOf(pecas);
	}

	private InventarioEstruturaMadeira.Peca criarViga(InventarioEstruturaMadeira.TipoPeca tipo,
		int indice, BigDecimal inicio, BigDecimal fim, InventarioEstruturaMadeira.Parametros parametros) {
		BigDecimal comprimento = fim.subtract(inicio);
		BigDecimal volume = comprimento.multiply(parametros.larguraViga()).multiply(parametros.alturaViga());
		return new InventarioEstruturaMadeira.Peca(tipo, indice, inicio, fim, comprimento, BigDecimal.ZERO,
			parametros.larguraViga(), parametros.alturaViga(), volume,
			volume.multiply(parametros.pesoEspecifico()));
	}
}
