package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Caminho preliminar vedacao -> baldrame -> pilares, sem verificacao resistente. */
public final class CalculadoraEstruturaMadeira {
	private final CalculadoraVigaMadeira calculadoraViga = new CalculadoraVigaMadeira();

	public Resultado calcular(InventarioEstruturaMadeira.Resultado inventario,
		List<BigDecimal> pesosVedacaoPorPainel) {
		return calcular(inventario, pesosVedacaoPorPainel,
			pesosVedacaoPorPainel == null ? null
				: pesosVedacaoPorPainel.stream().map(ignorado -> BigDecimal.ZERO).toList());
	}

	public Resultado calcular(InventarioEstruturaMadeira.Resultado inventario,
		List<BigDecimal> pesosVedacaoPorPainel, List<BigDecimal> reacoesPisoNoFrechal) {
		if (inventario == null || pesosVedacaoPorPainel == null) {
			throw new IllegalArgumentException("Inventario e pesos da vedacao sao obrigatorios");
		}
		var baldrames = inventario.pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.BALDRAME);
		var frechais = inventario.pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.FRECHAL);
		var pilares = inventario.pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.PILAR);
		if (reacoesPisoNoFrechal == null || reacoesPisoNoFrechal.size() != baldrames.size()
			|| pesosVedacaoPorPainel.size() != baldrames.size()
			|| frechais.size() != baldrames.size() || pilares.size() != baldrames.size() + 1) {
			throw new IllegalArgumentException("Cada painel exige baldrame, frechal e pilares nos seus eixos");
		}
		List<CalculadoraVigaMadeira.Resultado> resultadosBaldrame = new ArrayList<>();
		List<CalculadoraVigaMadeira.Resultado> resultadosFrechal = new ArrayList<>();
		for (int indice = 0; indice < baldrames.size(); indice++) {
			BigDecimal pesoVedacao = pesosVedacaoPorPainel.get(indice);
			BigDecimal reacaoPiso = reacoesPisoNoFrechal.get(indice);
			if (pesoVedacao == null || pesoVedacao.signum() < 0) {
				throw new IllegalArgumentException("Peso da vedacao deve ser nao negativo");
			}
			if (reacaoPiso == null || reacaoPiso.signum() < 0) {
				throw new IllegalArgumentException("Reacao do piso deve ser nao negativa");
			}
			var baldrame = baldrames.get(indice);
			var frechal = frechais.get(indice);
			if (baldrame.inicioHorizontal().compareTo(frechal.inicioHorizontal()) != 0
				|| baldrame.fimHorizontal().compareTo(frechal.fimHorizontal()) != 0) {
				throw new IllegalArgumentException("Baldrame e frechal devem compartilhar os eixos do painel");
			}
			BigDecimal pesoEspecifico = baldrame.pesoProprio().divide(baldrame.volume(), 12, RoundingMode.HALF_UP);
			BigDecimal qVedacao = pesoVedacao.divide(baldrame.comprimento(), 12, RoundingMode.HALF_UP);
			resultadosBaldrame.add(calculadoraViga.calcular(new CalculadoraVigaMadeira.Entrada(
				baldrame.comprimento(), baldrame.larguraSecao(), baldrame.alturaOuProfundidadeSecao(),
				pesoEspecifico, List.of(new CalculadoraVigaMadeira.ParcelaCarga("VEDACAO",
					"Peso da vedacao do painel", qVedacao, "PERMANENTE",
					"q = peso do painel / vao nominal do baldrame")))));
			resultadosFrechal.add(calculadoraViga.calcular(new CalculadoraVigaMadeira.Entrada(
				frechal.comprimento(), frechal.larguraSecao(), frechal.alturaOuProfundidadeSecao(),
				pesoEspecifico, reacaoPiso.signum() == 0 ? List.of() : List.of(
					new CalculadoraVigaMadeira.ParcelaCarga("PISO_SUPERIOR",
						"Reações dos barrotes superiores", reacaoPiso.divide(frechal.comprimento(),
							12, RoundingMode.HALF_UP), "PERMANENTE_E_VARIAVEL",
						"q equivalente = soma das reações dos barrotes no painel / vão do frechal")))));
		}
		List<BigDecimal> cargasPilares = new ArrayList<>();
		for (int indice = 0; indice < pilares.size(); indice++) {
			BigDecimal carga = pilares.get(indice).pesoProprio();
			if (indice > 0) carga = carga.add(resultadosBaldrame.get(indice - 1).reacaoApoioB())
				.add(resultadosFrechal.get(indice - 1).reacaoApoioB());
			if (indice < resultadosBaldrame.size()) carga = carga.add(resultadosBaldrame.get(indice).reacaoApoioA())
				.add(resultadosFrechal.get(indice).reacaoApoioA());
			cargasPilares.add(carga);
		}
		return new Resultado(List.copyOf(resultadosBaldrame), List.copyOf(resultadosFrechal),
			List.copyOf(cargasPilares), "NAO_VERIFICADO",
			"Vedacao apoiada somente nos baldrames; frechais recebem seu peso proprio e, se houver, reações dos barrotes. "
				+ "Reacoes das duas vigas e peso proprio de cada pilar sao somados no respectivo apoio.",
			"Sem ligacoes ou verificacao resistente. Cargas pontuais dos barrotes sao equivalidas a carga uniforme por painel para obter esforços preliminares; reacoes usam arredondamento a 10 casas decimais.");
	}

	public record Resultado(List<CalculadoraVigaMadeira.Resultado> baldrames,
		List<CalculadoraVigaMadeira.Resultado> frechais, List<BigDecimal> cargasAxiaisPilares,
		String estadoVerificacaoEstrutural, String memoriaCalculo, String limitacoes) { }
}
