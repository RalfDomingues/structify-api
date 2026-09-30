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
		if (comprimento == null || comprimento.signum() <= 0 || profundidade == null
			|| profundidade.signum() <= 0 || espessura == null || espessura.signum() <= 0) {
			throw new IllegalArgumentException("Comprimento, profundidade e espessura do piso devem ser positivos");
		}
		BigDecimal sobrecarga = tipoUso == null ? BigDecimal.ZERO
			: "PERSONALIZADO".equals(tipoUso) ? sobrecargaPersonalizada : SOBRECARGAS.get(tipoUso);
		if (sobrecarga == null || sobrecarga.signum() < 0) {
			throw new IllegalArgumentException("Informe um tipo de uso válido e sua sobrecarga não negativa");
		}
		int quantidade = comprimento.divide(ESPACAMENTO_MAXIMO, 0, RoundingMode.CEILING).intValueExact();
		BigDecimal faixa = comprimento.divide(BigDecimal.valueOf(quantidade), 12, RoundingMode.HALF_UP);
		BigDecimal cargaPermanentePorArea = espessura.multiply(PESO_ESPECIFICO);
		List<Barrote> barrotes = new ArrayList<>();
		List<BigDecimal> reacoesPaineis = new ArrayList<>();
		List<BigDecimal> reacoesPermanentesPaineis = new ArrayList<>();
		List<BigDecimal> reacoesVariaveisPaineis = new ArrayList<>();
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
			var calculo = calculadoraBarrote.calcular(new CalculadoraVigaMadeira.Entrada(profundidade,
				LARGURA_BARROTE, ALTURA_BARROTE, PESO_ESPECIFICO,
				List.of(new CalculadoraVigaMadeira.ParcelaCarga("ASSOALHO",
					"Peso próprio das tábuas de assoalho", cargaPermanentePorArea.multiply(larguraTributaria),
					"PERMANENTE", "q = espessura × peso específico × largura tributária"),
					new CalculadoraVigaMadeira.ParcelaCarga("USO",
						"Sobrecarga de uso", sobrecarga.multiply(larguraTributaria), "VARIAVEL",
						"q = sobrecarga de uso × largura tributária"))));
			int painel = localizarPainel(posicao, eixosPaineis);
			reacoesPaineis.set(painel, reacoesPaineis.get(painel).add(calculo.reacaoApoioA()));
			reacoesPermanentesPaineis.set(painel, reacoesPermanentesPaineis.get(painel)
				.add(calculo.reacaoPermanenteCaracteristica()));
			reacoesVariaveisPaineis.set(painel, reacoesVariaveisPaineis.get(painel)
				.add(calculo.reacaoVariavelCaracteristica()));
			barrotes.add(new Barrote(indice + 1, posicao, larguraTributaria, painel + 1,
				profundidade.multiply(LARGURA_BARROTE).multiply(ALTURA_BARROTE), calculo,
				calculo.reacaoApoioB()));
		}
		BigDecimal area = comprimento.multiply(profundidade);
		BigDecimal volumeAssoalho = area.multiply(espessura);
		BigDecimal volumeBarrotes = barrotes.stream().map(Barrote::volume)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		return new Resultado(area, espessura, profundidade, volumeAssoalho, volumeBarrotes,
			volumeAssoalho.add(volumeBarrotes), cargaPermanentePorArea, sobrecarga,
			List.copyOf(barrotes), List.copyOf(reacoesPaineis), "NAO_VERIFICADO",
			List.copyOf(reacoesPermanentesPaineis), List.copyOf(reacoesVariaveisPaineis),
			"Tábuas apoiadas em barrotes de 8 × 20 cm, distribuídos a até 0,50 m (hipótese). Cada barrote biapoiado recebe "
				+ "sua faixa tributária e entrega metade da carga ao frechal desta parede; a outra metade "
				+ "segue ao apoio externo explicitado na cena.",
			"Batista (2007), seção 3.5.5 e levantamento de seções; ABNT NBR 6120:2019, Tabela 10, p. 18 e 20; IPT, ficha pinho-do-paraná.",
			"Espaçamento, seções e apoio externo são hipóteses geométricas. Não verifica resistência, "
				+ "flecha, ligações ou estabilidade; o segundo apoio está fora do trecho de parede analisado.");
	}

	private int localizarPainel(BigDecimal x, List<BigDecimal> eixos) {
		for (int indice = 1; indice < eixos.size(); indice++) {
			if (x.compareTo(eixos.get(indice)) < 0 || indice == eixos.size() - 1) return indice - 1;
		}
		throw new IllegalArgumentException("Barrote fora dos painéis");
	}

	public record Barrote(int indice, BigDecimal posicaoHorizontal, BigDecimal larguraTributaria,
		int indicePainel, BigDecimal volume, CalculadoraVigaMadeira.Resultado solicitacao,
		BigDecimal reacaoApoioExterno) { }

	public record Resultado(BigDecimal area, BigDecimal espessuraAssoalho, BigDecimal profundidade,
		BigDecimal volumeAssoalho, BigDecimal volumeBarrotes, BigDecimal volumeTotal,
		BigDecimal pesoAssoalhoPorArea, BigDecimal sobrecargaUsoPorArea,
		List<Barrote> barrotes, List<BigDecimal> reacoesNoFrechalPorPainel,
		String estadoVerificacaoEstrutural, List<BigDecimal> reacoesPermanentesNoFrechalPorPainel,
		List<BigDecimal> reacoesVariaveisNoFrechalPorPainel,
		String memoriaCalculo, String fonte, String limitacoes) { }
}
