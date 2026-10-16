package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Assoalho superior e barrotes biapoiados entre este frechal e apoio externo. */
public final class CalculadoraPisoMadeira {
	private static final BigDecimal PESO_ESPECIFICO = new BigDecimal("5.3955");
	private static final BigDecimal ESPACAMENTO_MAXIMO = new BigDecimal("0.50");
	private static final BigDecimal LARGURA_BARROTE = new BigDecimal("0.08");
	private static final BigDecimal ALTURA_BARROTE = new BigDecimal("0.20");
	private static final Map<String, BigDecimal> SOBRECARGAS = Map.of(
		"RESIDENCIAL_GERAL", new BigDecimal("1.5"),
		"SERVICO_LAVANDERIA", new BigDecimal("2.0"),
		"VARANDA", new BigDecimal("2.5"));
	private final CalculadoraVigaMadeira calculadoraBarrote = new CalculadoraVigaMadeira();

	public Resultado calcular(BigDecimal comprimento, BigDecimal profundidade, BigDecimal espessura,
		String tipoUso, BigDecimal sobrecargaPersonalizada, List<BigDecimal> eixosPaineis) {
		return calcular(comprimento, profundidade, espessura, tipoUso, sobrecargaPersonalizada,
			eixosPaineis, List.of());
	}

	public Resultado calcular(BigDecimal comprimento, BigDecimal profundidade, BigDecimal espessura,
		String tipoUso, BigDecimal sobrecargaPersonalizada, List<BigDecimal> eixosPaineis,
		List<BigDecimal> apoiosIntermediarios) {
		if (comprimento == null || comprimento.signum() <= 0 || profundidade == null
			|| profundidade.signum() <= 0 || espessura == null || espessura.signum() <= 0) {
			throw new IllegalArgumentException("Comprimento, profundidade e espessura do piso devem ser positivos");
		}
		BigDecimal sobrecarga = tipoUso == null ? BigDecimal.ZERO
			: "PERSONALIZADO".equals(tipoUso) ? sobrecargaPersonalizada : SOBRECARGAS.get(tipoUso);
		if (sobrecarga == null || sobrecarga.signum() < 0) {
			throw new IllegalArgumentException("Informe um tipo de uso válido e sua sobrecarga não negativa");
		}
		List<BigDecimal> apoios = apoiosIntermediarios == null ? List.of() : apoiosIntermediarios;
		BigDecimal anterior = BigDecimal.ZERO;
		for (BigDecimal apoio : apoios) {
			if (apoio == null || apoio.compareTo(anterior) <= 0 || apoio.compareTo(profundidade) >= 0) {
				throw new IllegalArgumentException("Apoios intermediários do piso devem ser crescentes e internos ao vão");
			}
			anterior = apoio;
		}
		List<BigDecimal> eixosApoio = new ArrayList<>();
		eixosApoio.add(BigDecimal.ZERO);
		eixosApoio.addAll(apoios);
		eixosApoio.add(profundidade);
		int quantidade = comprimento.divide(ESPACAMENTO_MAXIMO, 0, RoundingMode.CEILING).intValueExact();
		BigDecimal faixa = comprimento.divide(BigDecimal.valueOf(quantidade), 12, RoundingMode.HALF_UP);
		BigDecimal cargaPermanentePorArea = espessura.multiply(PESO_ESPECIFICO);
		List<Barrote> barrotes = new ArrayList<>();
		List<BigDecimal> reacoesPaineis = new ArrayList<>();
		List<BigDecimal> reacoesPermanentesPaineis = new ArrayList<>();
		List<BigDecimal> reacoesVariaveisPaineis = new ArrayList<>();
		List<BigDecimal> reacoesPorApoio = new ArrayList<>();
		List<BigDecimal> reacoesPermanentesPorApoio = new ArrayList<>();
		List<BigDecimal> reacoesVariaveisPorApoio = new ArrayList<>();
		for (int indice = 0; indice < eixosApoio.size(); indice++) {
			reacoesPorApoio.add(BigDecimal.ZERO);
			reacoesPermanentesPorApoio.add(BigDecimal.ZERO);
			reacoesVariaveisPorApoio.add(BigDecimal.ZERO);
		}
		for (int indice = 1; indice < eixosPaineis.size(); indice++) {
			reacoesPaineis.add(BigDecimal.ZERO);
			reacoesPermanentesPaineis.add(BigDecimal.ZERO);
			reacoesVariaveisPaineis.add(BigDecimal.ZERO);
		}
		for (int indice = 0; indice < quantidade; indice++) {
			BigDecimal inicioFaixa = faixa.multiply(BigDecimal.valueOf(indice));
			BigDecimal fimFaixa = indice == quantidade - 1 ? comprimento : faixa.multiply(BigDecimal.valueOf(indice + 1));
			BigDecimal larguraTributaria = fimFaixa.subtract(inicioFaixa);
			BigDecimal posicao = inicioFaixa.add(fimFaixa).divide(BigDecimal.valueOf(2), 12, RoundingMode.HALF_UP);
			List<Trecho> trechos = new ArrayList<>();
			for (int trecho = 1; trecho < eixosApoio.size(); trecho++) {
				BigDecimal inicio = eixosApoio.get(trecho - 1);
				BigDecimal fim = eixosApoio.get(trecho);
				BigDecimal vaoTrecho = fim.subtract(inicio);
				var solicitacao = calculadoraBarrote.calcular(new CalculadoraVigaMadeira.Entrada(vaoTrecho,
					LARGURA_BARROTE, ALTURA_BARROTE, PESO_ESPECIFICO,
					List.of(new CalculadoraVigaMadeira.ParcelaCarga("ASSOALHO",
					"Peso próprio das tábuas de assoalho", cargaPermanentePorArea.multiply(larguraTributaria),
					"PERMANENTE", "q = espessura × peso específico × largura tributária"),
					new CalculadoraVigaMadeira.ParcelaCarga("USO",
						"Sobrecarga de uso", sobrecarga.multiply(larguraTributaria), "VARIAVEL",
						"q = sobrecarga de uso × largura tributária"))));
				trechos.add(new Trecho(inicio, fim, solicitacao));
			}
			for (int trecho = 0; trecho < trechos.size(); trecho++) {
				var solicitacaoTrecho = trechos.get(trecho).solicitacao();
				somar(reacoesPorApoio, trecho, solicitacaoTrecho.reacaoApoioA());
				somar(reacoesPorApoio, trecho + 1, solicitacaoTrecho.reacaoApoioB());
				somar(reacoesPermanentesPorApoio, trecho, solicitacaoTrecho.reacaoPermanenteCaracteristica());
				somar(reacoesPermanentesPorApoio, trecho + 1, solicitacaoTrecho.reacaoPermanenteCaracteristica());
				somar(reacoesVariaveisPorApoio, trecho, solicitacaoTrecho.reacaoVariavelCaracteristica());
				somar(reacoesVariaveisPorApoio, trecho + 1, solicitacaoTrecho.reacaoVariavelCaracteristica());
			}
			var calculo = trechos.get(0).solicitacao();
			int painel = localizarPainel(posicao, eixosPaineis);
			reacoesPaineis.set(painel, reacoesPaineis.get(painel).add(calculo.reacaoApoioA()));
			reacoesPermanentesPaineis.set(painel, reacoesPermanentesPaineis.get(painel)
				.add(calculo.reacaoPermanenteCaracteristica()));
			reacoesVariaveisPaineis.set(painel, reacoesVariaveisPaineis.get(painel)
				.add(calculo.reacaoVariavelCaracteristica()));
			BigDecimal reacaoApoioExterno = trechos.getLast().solicitacao().reacaoApoioB();
			barrotes.add(new Barrote(indice + 1, posicao, larguraTributaria, painel + 1,
				profundidade.multiply(LARGURA_BARROTE).multiply(ALTURA_BARROTE), calculo,
				reacaoApoioExterno, List.copyOf(trechos)));
		}
		BigDecimal area = comprimento.multiply(profundidade);
		BigDecimal volumeAssoalho = area.multiply(espessura);
		BigDecimal volumeBarrotes = barrotes.stream().map(Barrote::volume)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal pesoBarrotesTotal = volumeBarrotes.multiply(PESO_ESPECIFICO);
		return new Resultado(area, espessura, profundidade, volumeAssoalho, volumeBarrotes,
			volumeAssoalho.add(volumeBarrotes), pesoBarrotesTotal, cargaPermanentePorArea, sobrecarga,
			List.copyOf(barrotes), List.copyOf(reacoesPaineis), "NAO_VERIFICADO",
			List.copyOf(reacoesPermanentesPaineis), List.copyOf(reacoesVariaveisPaineis),
			"Tábuas apoiadas em barrotes de 8 × 20 cm, distribuídos a até 0,50 m (hipótese). Cada trecho biapoiado recebe "
				+ "sua faixa tributária e entrega reações aos dois apoios extremos. A reação no início do primeiro trecho "
				+ "é enviada ao frechal desta parede; as reações por posição nos demais apoios são reportadas separadamente.",
			"Batista (2007), seção 3.5.5 e levantamento de seções; ABNT NBR 6120:2019, Tabela 10, p. 18 e 20; IPT, ficha pinho-do-paraná.",
			"Espaçamento, seções e apoios são hipóteses geométricas. Os trechos são calculados como biapoiados independentes; "
				+ "não verifica continuidade, resistência, flecha, ligações, estabilidade ou soma das reações em esteios.",
			List.copyOf(eixosApoio), List.copyOf(reacoesPorApoio),
			List.copyOf(reacoesPermanentesPorApoio), List.copyOf(reacoesVariaveisPorApoio));
	}

	private void somar(List<BigDecimal> valores, int indice, BigDecimal parcela) {
		valores.set(indice, valores.get(indice).add(parcela));
	}

	private int localizarPainel(BigDecimal x, List<BigDecimal> eixos) {
		for (int indice = 1; indice < eixos.size(); indice++) {
			if (x.compareTo(eixos.get(indice)) < 0 || indice == eixos.size() - 1) return indice - 1;
		}
		throw new IllegalArgumentException("Barrote fora dos painéis");
	}

	public record Barrote(int indice, BigDecimal posicaoHorizontal, BigDecimal larguraTributaria,
		int indicePainel, BigDecimal volume, CalculadoraVigaMadeira.Resultado solicitacao,
		BigDecimal reacaoApoioExterno, List<Trecho> trechos) { }

	public record Trecho(BigDecimal inicio, BigDecimal fim,
		CalculadoraVigaMadeira.Resultado solicitacao) { }

	public record Resultado(BigDecimal area, BigDecimal espessuraAssoalho, BigDecimal profundidade,
		BigDecimal volumeAssoalho, BigDecimal volumeBarrotes, BigDecimal volumeTotal,
		BigDecimal pesoBarrotesTotal, BigDecimal pesoAssoalhoPorArea, BigDecimal sobrecargaUsoPorArea,
		List<Barrote> barrotes, List<BigDecimal> reacoesNoFrechalPorPainel,
		String estadoVerificacaoEstrutural, List<BigDecimal> reacoesPermanentesNoFrechalPorPainel,
		List<BigDecimal> reacoesVariaveisNoFrechalPorPainel,
		String memoriaCalculo, String fonte, String limitacoes,
		List<BigDecimal> posicoesApoios, List<BigDecimal> reacoesPorApoio,
		List<BigDecimal> reacoesPermanentesPorApoio, List<BigDecimal> reacoesVariaveisPorApoio) { }
}
