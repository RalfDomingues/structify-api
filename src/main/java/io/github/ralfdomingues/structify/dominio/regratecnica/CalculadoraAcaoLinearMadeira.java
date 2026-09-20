package io.github.ralfdomingues.structify.dominio.regratecnica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.dominio.estimativa.GeometriaMadeira;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Calcula o peso próprio instalado da composição controlada de madeira. */
public class CalculadoraAcaoLinearMadeira {

	private static final BigDecimal DUAS_FACES = new BigDecimal("2");
	private static final BigDecimal ESPESSURA_TABUA = new BigDecimal("0.022");
	private static final BigDecimal ESPACAMENTO_ESTEIOS = new BigDecimal("0.60");
	private static final BigDecimal SECAO_ESTEIO = new BigDecimal("0.10").multiply(new BigDecimal("0.10"));
	private static final BigDecimal SECAO_QUADRO = new BigDecimal("0.06").multiply(new BigDecimal("0.12"));
	private static final BigDecimal SECAO_MATA_JUNTA = new BigDecimal("0.06").multiply(new BigDecimal("0.012"));
	private static final BigDecimal SECAO_CAIBRO = new BigDecimal("0.05").multiply(new BigDecimal("0.06"));
	private static final BigDecimal PESO_ESPECIFICO_PEROBA_ROSA = new BigDecimal("7.65");

	public ResultadoAcaoLinearMadeira calcular(Parede parede, List<Abertura> aberturas) {
		BigDecimal volumeTabuas = parede.calcularAreaLiquida(aberturas).multiply(ESPESSURA_TABUA);
		BigDecimal quantidadeEsteios = parede.comprimento()
			.divide(ESPACAMENTO_ESTEIOS, 0, RoundingMode.CEILING).add(BigDecimal.ONE);
		BigDecimal volumeEsteios = quantidadeEsteios.multiply(parede.altura()).multiply(SECAO_ESTEIO);
		BigDecimal volumeQuadros = parede.comprimento().multiply(DUAS_FACES).multiply(SECAO_QUADRO);
		BigDecimal volumeMataJuntas = GeometriaMadeira.metrosMataJuntas(parede, aberturas).multiply(SECAO_MATA_JUNTA);
		BigDecimal volumeEnquadramento = calcularEnquadramentoVaos(aberturas).multiply(SECAO_CAIBRO);
		BigDecimal volumeTotal = volumeTabuas.add(volumeEsteios).add(volumeQuadros)
			.add(volumeMataJuntas).add(volumeEnquadramento);
		BigDecimal pesoTotal = volumeTotal.multiply(PESO_ESPECIFICO_PEROBA_ROSA);
		BigDecimal acaoLinear = pesoTotal.divide(parede.comprimento(), 2, RoundingMode.HALF_UP);

		return new ResultadoAcaoLinearMadeira(
			acaoLinear, volumeTotal.setScale(6, RoundingMode.HALF_UP), pesoTotal.setScale(2, RoundingMode.HALF_UP),
			volumeTabuas.setScale(6, RoundingMode.HALF_UP), volumeEsteios.setScale(6, RoundingMode.HALF_UP),
			volumeQuadros.setScale(6, RoundingMode.HALF_UP), volumeMataJuntas.setScale(6, RoundingMode.HALF_UP),
			volumeEnquadramento.setScale(6, RoundingMode.HALF_UP));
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
		BigDecimal volumeMataJuntas, BigDecimal volumeEnquadramento) { }

}
