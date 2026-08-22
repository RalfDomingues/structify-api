package io.github.ralfdomingues.structify.dominio.estimativa;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class ComposicaoMadeiraTradicional {

	private static final BigDecimal DOIS = new BigDecimal("2");
	private static final BigDecimal MODULO_TABUA = new BigDecimal("0.22");
	private static final BigDecimal ESPACAMENTO_PRELIMINAR_ESTEIOS = new BigDecimal("0.60");
	private static final String FONTE = "Zani (2013), Arquitetura em madeira, p. 60-74, especialmente desenho da p. 74";

	public EstimativaMaterial estimar(Parede parede, List<Abertura> aberturas, Material material) {
		BigDecimal areaLiquida = parede.calcularAreaLiquida(aberturas);
		BigDecimal areaTabuas = areaLiquida.setScale(4, RoundingMode.HALF_UP);
		BigDecimal tabuasEquivalentes = calcularTabuasEquivalentes(areaLiquida, parede.altura());
		BigDecimal quantidadeEsteios = parede.comprimento()
			.divide(ESPACAMENTO_PRELIMINAR_ESTEIOS, 0, RoundingMode.CEILING)
			.add(BigDecimal.ONE);
		BigDecimal metrosEsteios = quantidadeEsteios.multiply(parede.altura()).setScale(2, RoundingMode.HALF_UP);

		BigDecimal metrosQuadros = parede.comprimento()
			.multiply(DOIS)
			.setScale(2, RoundingMode.HALF_UP);

		BigDecimal metrosMataJuntas = calcularMetrosMataJuntas(parede, aberturas);
		BigDecimal metrosEnquadramentoVaos = calcularEnquadramentoVaos(aberturas)
			.setScale(2, RoundingMode.HALF_UP);
		BigDecimal quadrosEquivalentes = calcularPecasEquivalentes(metrosQuadros, parede.comprimento());
		BigDecimal mataJuntasEquivalentes = calcularPecasEquivalentes(metrosMataJuntas, parede.altura());
		BigDecimal enquadramentoEquivalente = calcularPecasEquivalentes(metrosEnquadramentoVaos, parede.altura());

		List<EstimativaComponente> componentes = new ArrayList<>();
		componentes.add(new EstimativaComponente(
			"Tábuas verticais de fechamento",
			areaTabuas,
			"m²",
			"área líquida " + areaLiquida.toPlainString() + " m²; uma colocação de tábuas no modelo tradicional adotado",
			"NENHUMA_PERDA_CONSIDERADA", null, "Não se aplica", "Nenhum acréscimo de perda aplicado"
		));
		componentes.add(new EstimativaComponente(
			"Tábuas equivalentes de 22 cm",
			tabuasEquivalentes,
			"un",
			"arredondamento para cima de área líquida / (0,22 m x altura); equivalência para estimativa, sem plano de corte",
			"NENHUMA_PERDA_CONSIDERADA", null, "Não se aplica", "Nenhum acréscimo de perda aplicado"
		));
		componentes.add(new EstimativaComponente(
			"Esteios verticais",
			quantidadeEsteios,
			"un",
			metrosEsteios.toPlainString() + " m lineares / " + parede.altura().toPlainString() +
				" m por peça = " + quantidadeEsteios.toPlainString() +
				" peças; modelo geométrico preliminar com espaçamento de 0,60 m",
			"NENHUMA_PERDA_CONSIDERADA", null, "Não se aplica", "Nenhum acréscimo de perda aplicado"
		));
		componentes.add(new EstimativaComponente(
			"Quadros inferior e superior",
			quadrosEquivalentes,
			"un",
			metrosQuadros.toPlainString() + " m lineares / " + parede.comprimento().toPlainString() + " m por peça = " + quadrosEquivalentes.toPlainString() + " peças equivalentes; os quadros inferior e superior são as peças horizontais que delimitam e conectam a armação",
			"NENHUMA_PERDA_CONSIDERADA", null, "Não se aplica", "Nenhum acréscimo de perda aplicado"
		));
		componentes.add(new EstimativaComponente(
			"Mata-juntas de 6 cm",
			mataJuntasEquivalentes,
			"un",
			metrosMataJuntas.toPlainString() + " m lineares / " + parede.altura().toPlainString() + " m por peça = " + mataJuntasEquivalentes.toPlainString() + " peças equivalentes; as mata-juntas permanecem nas faces interna e externa e os trechos nos vãos são descontados",
			"NENHUMA_PERDA_CONSIDERADA", null, "Não se aplica", "Nenhum acréscimo de perda aplicado"
		));
		if (!aberturas.isEmpty()) {
			componentes.add(new EstimativaComponente(
				"Caibros para enquadramento dos vãos",
				enquadramentoEquivalente,
				"un",
				metrosEnquadramentoVaos.toPlainString() + " m lineares / " + parede.altura().toPlainString() + " m por peça de referência = " + enquadramentoEquivalente.toPlainString() + " peças equivalentes; portas usam duas laterais e uma superior, e janelas usam duas laterais, uma superior e uma inferior",
				"NENHUMA_PERDA_CONSIDERADA", null, "Não se aplica", "Nenhum acréscimo de perda aplicado"
			));
		}

		return new EstimativaMaterial(
			material.codigo(),
			material.nome(),
			areaTabuas,
			"m²",
			material.percentualPerda(),
			"Vedação simplificada autoportante baseada na variante controlada do norte do Paraná: uma colocação de tábuas e mata-juntas nas faces interna e externa. " + FONTE + ". Quantitativo educacional preliminar; não dimensiona seções, ligações ou resistência.",
			List.copyOf(componentes)
		);
	}

	private BigDecimal calcularTabuasEquivalentes(BigDecimal areaLiquida, BigDecimal altura) {
		return areaLiquida
			.divide(MODULO_TABUA.multiply(altura), 8, RoundingMode.HALF_UP)
			.setScale(0, RoundingMode.CEILING);
	}

	private BigDecimal calcularMetrosMataJuntas(Parede parede, List<Abertura> aberturas) {
		List<IntervaloAbertura> intervalos = posicionarAberturas(aberturas);
		BigDecimal metros = BigDecimal.ZERO;

		for (BigDecimal posicao = MODULO_TABUA;
			posicao.compareTo(parede.comprimento()) < 0;
			posicao = posicao.add(MODULO_TABUA)) {
			BigDecimal trechoNoVao = alturaDoVaoNaPosicao(intervalos, posicao);
			metros = metros.add(parede.altura().subtract(trechoNoVao));
		}

		return metros.multiply(DOIS).setScale(2, RoundingMode.HALF_UP);
	}

	private BigDecimal alturaDoVaoNaPosicao(List<IntervaloAbertura> intervalos, BigDecimal posicao) {
		return intervalos.stream()
			.filter(intervalo -> intervalo.contem(posicao))
			.map(IntervaloAbertura::altura)
			.findFirst()
			.orElse(BigDecimal.ZERO);
	}

	private List<IntervaloAbertura> posicionarAberturas(List<Abertura> aberturas) {
		List<IntervaloAbertura> intervalos = new ArrayList<>();
		BigDecimal inicio = BigDecimal.ZERO;

		for (Abertura abertura : aberturas) {
			for (int indice = 0; indice < abertura.quantidade(); indice++) {
				BigDecimal fim = inicio.add(abertura.largura());
				intervalos.add(new IntervaloAbertura(inicio, fim, abertura.altura()));
				inicio = fim;
			}
		}

		return intervalos;
	}

	private BigDecimal calcularEnquadramentoVaos(List<Abertura> aberturas) {
		return aberturas.stream()
			.map(abertura -> {
				BigDecimal laterais = abertura.altura().multiply(new BigDecimal("2"));
				BigDecimal horizontais = abertura.tipo() == TipoAbertura.PORTA
					? abertura.largura()
					: abertura.largura().multiply(new BigDecimal("2"));
				return laterais.add(horizontais).multiply(BigDecimal.valueOf(abertura.quantidade()));
			})
			.reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	private BigDecimal calcularPecasEquivalentes(BigDecimal metrosLineares, BigDecimal comprimentoPorPeca) {
		if (metrosLineares.signum() == 0) {
			return BigDecimal.ZERO;
		}

		return metrosLineares.divide(comprimentoPorPeca, 0, RoundingMode.CEILING);
	}

	private record IntervaloAbertura(BigDecimal inicio, BigDecimal fim, BigDecimal altura) {

		private boolean contem(BigDecimal posicao) {
			return posicao.compareTo(inicio) > 0 && posicao.compareTo(fim) < 0;
		}
	}
}
