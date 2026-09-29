package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga;

/** Caminho preliminar vedacao -> baldrame/frechal -> esteios, com comparação resistente por seção. */
public final class CalculadoraEstruturaMadeira {
	private final CalculadoraVigaMadeira calculadoraViga = new CalculadoraVigaMadeira();
	private final CalculadoraResistenciaCompressaoMadeira calculadoraResistenciaPilar =
		new CalculadoraResistenciaCompressaoMadeira();

	public Resultado calcular(InventarioEstruturaMadeira.Resultado inventario,
		List<BigDecimal> pesosVedacaoPorPainel) {
		return calcular(inventario, pesosVedacaoPorPainel,
			pesosVedacaoPorPainel == null ? null
				: pesosVedacaoPorPainel.stream().map(ignorado -> BigDecimal.ZERO).toList());
	}

	public Resultado calcular(InventarioEstruturaMadeira.Resultado inventario,
		List<BigDecimal> pesosVedacaoPorPainel, List<BigDecimal> reacoesPisoNoFrechal) {
		return calcular(inventario, pesosVedacaoPorPainel, reacoesPisoNoFrechal, null, false);
	}

	public Resultado calcular(InventarioEstruturaMadeira.Resultado inventario,
		List<BigDecimal> pesosVedacaoPorPainel, List<BigDecimal> reacoesPermanentesPiso,
		List<BigDecimal> reacoesVariaveisPiso) {
		return calcular(inventario, pesosVedacaoPorPainel, reacoesPermanentesPiso, reacoesVariaveisPiso, true);
	}

	private Resultado calcular(InventarioEstruturaMadeira.Resultado inventario,
		List<BigDecimal> pesosVedacaoPorPainel, List<BigDecimal> reacoesPisoNoFrechal,
		List<BigDecimal> reacoesVariaveisPiso, boolean naturezaSeparada) {
		if (inventario == null || pesosVedacaoPorPainel == null) {
			throw new IllegalArgumentException("Inventario e pesos da vedacao sao obrigatorios");
		}
		var baldrames = inventario.pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.BALDRAME);
		var frechais = inventario.pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.FRECHAL);
		var pilares = inventario.pecasDoTipo(InventarioEstruturaMadeira.TipoPeca.PILAR);
		if ((!naturezaSeparada && (reacoesPisoNoFrechal == null || reacoesPisoNoFrechal.size() != baldrames.size()))
			|| (naturezaSeparada && (reacoesPisoNoFrechal == null || reacoesVariaveisPiso == null
				|| reacoesPisoNoFrechal.size() != baldrames.size() || reacoesVariaveisPiso.size() != baldrames.size()))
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
			BigDecimal reacaoVariavel = naturezaSeparada ? reacoesVariaveisPiso.get(indice) : BigDecimal.ZERO;
			if (reacaoPiso == null || reacaoPiso.signum() < 0 || reacaoVariavel == null || reacaoVariavel.signum() < 0) {
				throw new IllegalArgumentException("Reacao do piso deve ser nao negativa");
			}
			var baldrame = baldrames.get(indice);
			var frechal = frechais.get(indice);
			var pilarA = pilares.get(indice);
			var pilarB = pilares.get(indice + 1);
			if (baldrame.inicioHorizontal().compareTo(frechal.inicioHorizontal()) != 0
				|| baldrame.fimHorizontal().compareTo(frechal.fimHorizontal()) != 0) {
				throw new IllegalArgumentException("Baldrame e frechal devem compartilhar os eixos do painel");
			}
			BigDecimal pesoEspecifico = baldrame.pesoProprio().divide(baldrame.volume(), 12, RoundingMode.HALF_UP);
			BigDecimal qVedacao = pesoVedacao.divide(baldrame.comprimento(), 12, RoundingMode.HALF_UP);
			BigDecimal vaoBaldrame = vaoTeorico(baldrame.comprimento(), pilarA.larguraSecao(),
				pilarB.larguraSecao(), baldrame.alturaOuProfundidadeSecao());
			BigDecimal vaoFrechal = vaoTeorico(frechal.comprimento(), pilarA.larguraSecao(),
				pilarB.larguraSecao(), frechal.alturaOuProfundidadeSecao());
			resultadosBaldrame.add(calculadoraViga.calcular(new CalculadoraVigaMadeira.Entrada(
				vaoBaldrame, baldrame.larguraSecao(), baldrame.alturaOuProfundidadeSecao(),
				pesoEspecifico, List.of(new CalculadoraVigaMadeira.ParcelaCarga("VEDACAO",
					"Peso da vedacao do painel", qVedacao, "PERMANENTE",
					"q = peso do painel / vao nominal do baldrame")), baldrame.comprimento())));
			var parcelasFrechal = new ArrayList<CalculadoraVigaMadeira.ParcelaCarga>();
			if (naturezaSeparada) {
				if (reacaoPiso.signum() > 0) parcelasFrechal.add(new CalculadoraVigaMadeira.ParcelaCarga(
					"PISO_SUPERIOR_G", "Reações permanentes dos barrotes superiores",
					reacaoPiso.divide(frechal.comprimento(), 12, RoundingMode.HALF_UP), "PERMANENTE",
					"q equivalente = soma das reações permanentes dos barrotes / vão do frechal"));
				if (reacaoVariavel.signum() > 0) parcelasFrechal.add(new CalculadoraVigaMadeira.ParcelaCarga(
					"PISO_SUPERIOR_Q", "Reações variáveis dos barrotes superiores",
					reacaoVariavel.divide(frechal.comprimento(), 12, RoundingMode.HALF_UP), "VARIAVEL",
					"q equivalente = soma das reações variáveis dos barrotes / vão do frechal"));
			} else if (reacaoPiso.signum() > 0) parcelasFrechal.add(new CalculadoraVigaMadeira.ParcelaCarga(
				"PISO_SUPERIOR", "Reações dos barrotes superiores", reacaoPiso.divide(frechal.comprimento(),
					12, RoundingMode.HALF_UP), "PERMANENTE_E_VARIAVEL",
				"q equivalente = soma das reações dos barrotes no painel / vão do frechal"));
			resultadosFrechal.add(calculadoraViga.calcular(new CalculadoraVigaMadeira.Entrada(
				vaoFrechal, frechal.larguraSecao(), frechal.alturaOuProfundidadeSecao(),
				pesoEspecifico, List.copyOf(parcelasFrechal), frechal.comprimento())));
		}
		List<BigDecimal> cargasPilares = new ArrayList<>();
		List<ResultadoLimiteCarga> limitesPilares = new ArrayList<>();
		for (int indice = 0; indice < pilares.size(); indice++) {
			BigDecimal carga = pilares.get(indice).pesoProprio();
			BigDecimal permanente = pilares.get(indice).pesoProprio();
			BigDecimal variavel = BigDecimal.ZERO;
			if (indice > 0) {
				var baldrame = resultadosBaldrame.get(indice - 1);
				var frechal = resultadosFrechal.get(indice - 1);
				carga = carga.add(baldrame.reacaoApoioB()).add(frechal.reacaoApoioB());
				permanente = permanente.add(baldrame.reacaoApoioB()).add(frechal.reacaoPermanenteCaracteristica());
				variavel = variavel.add(frechal.reacaoVariavelCaracteristica());
			}
			if (indice < resultadosBaldrame.size()) {
				var baldrame = resultadosBaldrame.get(indice);
				var frechal = resultadosFrechal.get(indice);
				carga = carga.add(baldrame.reacaoApoioA()).add(frechal.reacaoApoioA());
				permanente = permanente.add(baldrame.reacaoApoioA()).add(frechal.reacaoPermanenteCaracteristica());
				variavel = variavel.add(frechal.reacaoVariavelCaracteristica());
			}
			cargasPilares.add(carga);
			boolean parcelasClassificadas = (indice == 0
				|| "CALCULADO_COMPARAVEL".equals(resultadosFrechal.get(indice - 1).resistenciaFlexao().estado()))
				&& (indice == resultadosFrechal.size()
				|| "CALCULADO_COMPARAVEL".equals(resultadosFrechal.get(indice).resistenciaFlexao().estado()));
			if (parcelasClassificadas) {
				BigDecimal solicitacao = permanente.multiply(new BigDecimal("1.3"))
					.add(variavel.multiply(new BigDecimal("1.4")));
				limitesPilares.add(calculadoraResistenciaPilar.calcular(solicitacao,
					pilares.get(indice).larguraSecao(), pilares.get(indice).alturaOuProfundidadeSecao()));
			} else {
				limitesPilares.add(new ResultadoLimiteCarga("DADOS_INSUFICIENTES", null, null, false,
					"PERFIL_INTERNO_C14_COMPRIMIDO", "ABNT NBR 7190-1:2022, 6.3.3.",
					"A natureza permanente/variável de uma carga recebida não está classificada; não é possível formar uma solicitação de cálculo comparável."));
			}
		}
		return new Resultado(List.copyOf(resultadosBaldrame), List.copyOf(resultadosFrechal),
			List.copyOf(cargasPilares), List.copyOf(limitesPilares), "NAO_VERIFICADO",
			"Vedacao apoiada somente nos baldrames; frechais recebem seu peso proprio e, se houver, reações dos barrotes. "
				+ "Reacoes das duas vigas e peso proprio de cada pilar sao somados no respectivo apoio.",
			"Sem ligacoes ou verificacao resistente. Cargas pontuais dos barrotes sao equivalidas a carga uniforme por painel para obter esforços preliminares; reacoes usam arredondamento a 10 casas decimais.");
	}

	private BigDecimal vaoTeorico(BigDecimal distanciaEixos, BigDecimal larguraA,
		BigDecimal larguraB, BigDecimal altura) {
		BigDecimal vaoLivre = distanciaEixos.subtract(larguraA.add(larguraB)
			.divide(BigDecimal.valueOf(2), 12, RoundingMode.HALF_UP));
		BigDecimal acrescimo = altura.min(new BigDecimal("0.10"));
		return distanciaEixos.min(vaoLivre.add(acrescimo));
	}

	public record Resultado(List<CalculadoraVigaMadeira.Resultado> baldrames,
		List<CalculadoraVigaMadeira.Resultado> frechais, List<BigDecimal> cargasAxiaisPilares,
		List<ResultadoLimiteCarga> limitesCargaPilares,
		String estadoVerificacaoEstrutural, String memoriaCalculo, String limitacoes) { }
}
