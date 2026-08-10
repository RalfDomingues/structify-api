package io.github.ralfdomingues.structify.dominio.regratecnica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Calcula o peso próprio instalado da composição controlada de madeira. */
public class CalculadoraAcaoLinearMadeira {

	private static final BigDecimal DUAS_FACES = new BigDecimal("2");
	private static final BigDecimal MODULO_TABUA = new BigDecimal("0.22");
	private static final BigDecimal ESPESSURA_TABUA = new BigDecimal("0.022");
	private static final BigDecimal ESPACAMENTO_ESTEIOS = new BigDecimal("0.60");
	private static final BigDecimal SECAO_ESTEIO = new BigDecimal("0.10").multiply(new BigDecimal("0.10"));
	private static final BigDecimal SECAO_QUADRO = new BigDecimal("0.06").multiply(new BigDecimal("0.12"));
	private static final BigDecimal SECAO_MATA_JUNTA = new BigDecimal("0.06").multiply(new BigDecimal("0.012"));
	private static final BigDecimal SECAO_CAIBRO = new BigDecimal("0.05").multiply(new BigDecimal("0.06"));
	private static final BigDecimal PESO_ESPECIFICO_PEROBA_ROSA = new BigDecimal("7.65");

	public ResultadoAcaoLinearMadeira calcular(Parede parede, List<Abertura> aberturas) {
		BigDecimal areaTabuasInstalada = parede.calcularAreaLiquida(aberturas).multiply(DUAS_FACES);
		BigDecimal volumeTabuas = areaTabuasInstalada.multiply(ESPESSURA_TABUA);

		BigDecimal quantidadeEsteios = parede.comprimento()
			.divide(ESPACAMENTO_ESTEIOS, 0, RoundingMode.CEILING).add(BigDecimal.ONE);
		BigDecimal metrosEsteios = quantidadeEsteios.multiply(parede.altura());
		BigDecimal volumeEsteios = metrosEsteios.multiply(SECAO_ESTEIO);

		BigDecimal metrosQuadros = parede.comprimento().multiply(DUAS_FACES);
		BigDecimal volumeQuadros = metrosQuadros.multiply(SECAO_QUADRO);

		BigDecimal metrosMataJuntas = calcularMetrosMataJuntasInstalados(parede, aberturas);
		BigDecimal volumeMataJuntas = metrosMataJuntas.multiply(SECAO_MATA_JUNTA);

		BigDecimal metrosEnquadramento = calcularEnquadramentoVaos(aberturas);
		BigDecimal volumeEnquadramento = metrosEnquadramento.multiply(SECAO_CAIBRO);

		BigDecimal volumeTotal = volumeTabuas.add(volumeEsteios).add(volumeQuadros)
			.add(volumeMataJuntas).add(volumeEnquadramento);
		BigDecimal pesoTotal = volumeTotal.multiply(PESO_ESPECIFICO_PEROBA_ROSA);
		BigDecimal acaoLinear = pesoTotal.divide(parede.comprimento(), 2, RoundingMode.HALF_UP);

		return new ResultadoAcaoLinearMadeira(
			acaoLinear, volumeTotal.setScale(6, RoundingMode.HALF_UP), pesoTotal.setScale(2, RoundingMode.HALF_UP),
			volumeTabuas.setScale(6, RoundingMode.HALF_UP), volumeEsteios.setScale(6, RoundingMode.HALF_UP),
			volumeQuadros.setScale(6, RoundingMode.HALF_UP), volumeMataJuntas.setScale(6, RoundingMode.HALF_UP),
			volumeEnquadramento.setScale(6, RoundingMode.HALF_UP)
		);
	}

	private BigDecimal calcularMetrosMataJuntasInstalados(Parede parede, List<Abertura> aberturas) {
		List<IntervaloAbertura> intervalos = posicionarAberturas(aberturas);
		BigDecimal metros = BigDecimal.ZERO;
		for (BigDecimal posicao = MODULO_TABUA; posicao.compareTo(parede.comprimento()) < 0;
			posicao = posicao.add(MODULO_TABUA)) {
			BigDecimal posicaoAtual = posicao;
			BigDecimal alturaNoVao = intervalos.stream().filter(intervalo -> intervalo.contem(posicaoAtual))
				.map(IntervaloAbertura::altura).findFirst().orElse(BigDecimal.ZERO);
			metros = metros.add(parede.altura().subtract(alturaNoVao));
		}
		return metros.multiply(DUAS_FACES);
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
		return aberturas.stream().map(abertura -> {
			BigDecimal laterais = abertura.altura().multiply(DUAS_FACES);
			BigDecimal horizontais = abertura.tipo() == TipoAbertura.PORTA
				? abertura.largura() : abertura.largura().multiply(DUAS_FACES);
			return laterais.add(horizontais).multiply(BigDecimal.valueOf(abertura.quantidade()));
		}).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	public record ResultadoAcaoLinearMadeira(
		BigDecimal acaoLinear, BigDecimal volumeTotal, BigDecimal pesoTotal,
		BigDecimal volumeTabuas, BigDecimal volumeEsteios, BigDecimal volumeQuadros,
		BigDecimal volumeMataJuntas, BigDecimal volumeEnquadramento
	) {
	}

	private record IntervaloAbertura(BigDecimal inicio, BigDecimal fim, BigDecimal altura) {
		private boolean contem(BigDecimal posicao) {
			return posicao.compareTo(inicio) > 0 && posicao.compareTo(fim) < 0;
		}
	}
}
