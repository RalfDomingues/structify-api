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

	private static final BigDecimal CEM = new BigDecimal("100");
	private static final BigDecimal MODULO_TABUA = new BigDecimal("0.22");
	private static final BigDecimal ESPACAMENTO_PRELIMINAR_ESTEIOS = new BigDecimal("0.60");
	private static final String FONTE = "Zani (2013), Arquitetura em madeira, p. 60-74, especialmente desenho da p. 74";

	public EstimativaMaterial estimar(Parede parede, List<Abertura> aberturas, Material material) {
		BigDecimal fatorPerda = fatorPerda(material);
		BigDecimal areaLiquida = parede.calcularAreaLiquida(aberturas);
		BigDecimal areaTabuas = areaLiquida.multiply(fatorPerda).setScale(4, RoundingMode.HALF_UP);
		BigDecimal tabuasEquivalentes = calcularTabuasEquivalentes(areaLiquida, parede.altura(), fatorPerda);

		BigDecimal quantidadeEsteios = parede.comprimento()
			.divide(ESPACAMENTO_PRELIMINAR_ESTEIOS, 0, RoundingMode.CEILING)
			.add(BigDecimal.ONE);
		BigDecimal metrosEsteios = quantidadeEsteios
			.multiply(parede.altura())
			.multiply(fatorPerda)
			.setScale(2, RoundingMode.HALF_UP);
		BigDecimal metrosQuadros = parede.comprimento()
			.multiply(new BigDecimal("2"))
			.multiply(fatorPerda)
			.setScale(2, RoundingMode.HALF_UP);

		BigDecimal quantidadeJuntas = parede.comprimento()
			.divide(MODULO_TABUA, 0, RoundingMode.CEILING)
			.subtract(BigDecimal.ONE)
			.max(BigDecimal.ZERO);
		BigDecimal metrosMataJuntas = calcularMetrosMataJuntas(parede, aberturas, fatorPerda);
		BigDecimal metrosEnquadramentoVaos = calcularEnquadramentoVaos(aberturas)
			.multiply(fatorPerda)
			.setScale(2, RoundingMode.HALF_UP);

		List<EstimativaComponente> componentes = new ArrayList<>();
		componentes.add(new EstimativaComponente(
			"Tábuas verticais de fechamento",
			areaTabuas,
			"m²",
			"área líquida " + areaLiquida.toPlainString() + " m² x fator de perda " + fatorPerda.toPlainString()
		));
		componentes.add(new EstimativaComponente(
			"Tábuas equivalentes de 22 cm",
			tabuasEquivalentes,
			"un",
			"arredondamento para cima de área líquida / (0,22 m x altura) x fator de perda; equivalência para estimativa, sem plano de corte"
		));
		componentes.add(new EstimativaComponente(
			"Esteios verticais",
			metrosEsteios,
			"m lineares",
			quantidadeEsteios.toPlainString() + " esteios x altura x fator de perda; espaçamento de 0,60 m é hipótese preliminar pendente de validação técnica"
		));
		componentes.add(new EstimativaComponente(
			"Quadros inferior e superior",
			metrosQuadros,
			"m lineares",
			"2 x comprimento x fator de perda; os vãos não descontam os quadros principais"
		));
		componentes.add(new EstimativaComponente(
			"Mata-juntas de 6 cm",
			metrosMataJuntas,
			"m lineares",
			quantidadeJuntas.toPlainString() + " juntas no módulo de 0,22 m; são descontados os trechos que atravessariam os vãos; resultado x fator de perda"
		));
		if (!aberturas.isEmpty()) {
			componentes.add(new EstimativaComponente(
				"Caibros para enquadramento dos vãos",
				metrosEnquadramentoVaos,
				"m lineares",
				"portas: 2 x altura + largura superior; janelas: 2 x altura + 2 x largura; resultado x fator de perda"
			));
		}

		return new EstimativaMaterial(
			material.codigo(),
			material.nome(),
			areaTabuas,
			"m²",
			material.percentualPerda(),
			"Variante controlada do norte do Paraná, com tábuas de 22 cm e mata-juntas de 6 cm. " + FONTE + ". Quantitativo educacional preliminar; não dimensiona seções, ligações ou resistência.",
			List.copyOf(componentes)
		);
	}

	private BigDecimal calcularTabuasEquivalentes(BigDecimal areaLiquida, BigDecimal altura, BigDecimal fatorPerda) {
		return areaLiquida
			.divide(MODULO_TABUA.multiply(altura), 8, RoundingMode.HALF_UP)
			.multiply(fatorPerda)
			.setScale(0, RoundingMode.CEILING);
	}

	private BigDecimal calcularMetrosMataJuntas(Parede parede, List<Abertura> aberturas, BigDecimal fatorPerda) {
		List<IntervaloAbertura> intervalos = posicionarAberturas(aberturas);
		BigDecimal metros = BigDecimal.ZERO;

		for (BigDecimal posicao = MODULO_TABUA;
			posicao.compareTo(parede.comprimento()) < 0;
			posicao = posicao.add(MODULO_TABUA)) {
			BigDecimal trechoNoVao = alturaDoVaoNaPosicao(intervalos, posicao);
			metros = metros.add(parede.altura().subtract(trechoNoVao));
		}

		return metros.multiply(fatorPerda).setScale(2, RoundingMode.HALF_UP);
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

	private BigDecimal fatorPerda(Material material) {
		return BigDecimal.ONE.add(material.percentualPerda().divide(CEM, 4, RoundingMode.HALF_UP));
	}

	private record IntervaloAbertura(BigDecimal inicio, BigDecimal fim, BigDecimal altura) {

		private boolean contem(BigDecimal posicao) {
			return posicao.compareTo(inicio) > 0 && posicao.compareTo(fim) < 0;
		}
	}
}
