package io.github.ralfdomingues.structify.dominio.estimativa;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.material.SistemaConstrutivo;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public class CalculadoraEstimativaMaterial {

	private static final BigDecimal CEM = new BigDecimal("100");
	private static final BigDecimal ESPACAMENTO_MONTANTES = new BigDecimal("0.60");
	private static final BigDecimal MODULO_TABUA = new BigDecimal("0.20");
	private static final BigDecimal ESPESSURA_ALVENARIA_CONTROLADA = new BigDecimal("0.09");

	public EstimativaMaterial estimar(Parede parede, Material material) {
		if (material.sistemaConstrutivo() == SistemaConstrutivo.TABUA_E_MATA_JUNTA) {
			return estimarMadeira(parede.calcularArea(), parede.comprimento(), parede.altura(), material);
		}
		return estimarAlvenaria(parede.calcularArea(), parede.espessura(), false, material);
	}

	public EstimativaMaterial estimarMadeira(
		BigDecimal areaLiquida,
		BigDecimal comprimento,
		BigDecimal altura,
		Material material
	) {
		BigDecimal fatorPerda = fatorPerda(material);
		BigDecimal areaTabuas = areaLiquida.multiply(fatorPerda).setScale(4, RoundingMode.HALF_UP);
		BigDecimal quantidadeMontantes = comprimento.divide(ESPACAMENTO_MONTANTES, 0, RoundingMode.CEILING).add(BigDecimal.ONE);
		BigDecimal metrosMontantes = quantidadeMontantes.multiply(altura).multiply(fatorPerda).setScale(2, RoundingMode.HALF_UP);
		BigDecimal metrosHorizontais = comprimento.multiply(new BigDecimal("2")).multiply(fatorPerda).setScale(2, RoundingMode.HALF_UP);
		BigDecimal quantidadeMataJuntas = comprimento.divide(MODULO_TABUA, 0, RoundingMode.CEILING).subtract(BigDecimal.ONE).max(BigDecimal.ZERO);
		BigDecimal metrosMataJuntas = quantidadeMataJuntas.multiply(altura).multiply(fatorPerda).setScale(2, RoundingMode.HALF_UP);

		return new EstimativaMaterial(
			material.codigo(),
			material.nome(),
			areaTabuas,
			material.unidadeEstimativa(),
			material.percentualPerda(),
			"área líquida de fechamento x (1 + percentual de perda)",
			List.of(
				new EstimativaComponente("Tábuas verticais de fechamento", areaTabuas, "m²", "área líquida x fator de perda"),
				new EstimativaComponente("Montantes verticais", metrosMontantes, "m lineares", quantidadeMontantes.toPlainString() + " montantes x altura x fator de perda; espaçamento preliminar de 0,60 m"),
				new EstimativaComponente("Peças horizontais inferior e superior", metrosHorizontais, "m lineares", "2 x comprimento x fator de perda"),
				new EstimativaComponente("Mata-juntas", metrosMataJuntas, "m lineares", quantidadeMataJuntas.toPlainString() + " juntas x altura x fator de perda; módulo preliminar de tábua de 0,20 m")
			)
		);
	}

	public EstimativaMaterial estimarAlvenaria(
		BigDecimal areaLiquida,
		BigDecimal espessura,
		boolean comVaos,
		Material material
	) {
		if (espessura.compareTo(ESPESSURA_ALVENARIA_CONTROLADA) != 0) {
			throw new AnaliseGeometricaInvalidaException(
				"A composição de alvenaria selecionada utiliza bloco de 9 cm. Informe espessura de 9 cm para receber os quantitativos SINAPI."
			);
		}

		ComposicaoAlvenariaSinapi composicao = ComposicaoAlvenariaSinapi.selecionar(material, areaLiquida, comVaos);
		BigDecimal blocosCalculados = areaLiquida.multiply(composicao.blocosPorMetroQuadrado());
		BigDecimal blocosInteiros = blocosCalculados.setScale(0, RoundingMode.CEILING);
		BigDecimal argamassa = areaLiquida
			.multiply(composicao.argamassaPorMetroQuadrado())
			.setScale(4, RoundingMode.HALF_UP);
		String referencia = "SINAPI " + composicao.codigoSinapi() + ", Caderno Alvenaria de vedação - Lote 1, p. " + composicao.paginaImpressa();

		return new EstimativaMaterial(
			material.codigo(),
			material.nome(),
			blocosInteiros,
			"un",
			BigDecimal.ZERO,
			"Composição controlada por área líquida, presença de vãos e bloco de 9 cm. " + referencia,
			List.of(
				new EstimativaComponente(
					material == Material.BLOCO_CERAMICO ? "Blocos cerâmicos 9 x 19 x 19 cm" : "Blocos de concreto 9 x 19 x 39 cm",
					blocosInteiros,
					"un",
					"área líquida x " + composicao.blocosPorMetroQuadrado().toPlainString() + " un/m² = " + blocosCalculados.setScale(4, RoundingMode.HALF_UP).toPlainString() + " un; arredondado para cima. O coeficiente SINAPI já considera perdas. " + referencia
				),
				new EstimativaComponente(
					"Argamassa de assentamento 1:2:8",
					argamassa,
					"m³",
					"área líquida x " + composicao.argamassaPorMetroQuadrado().toPlainString() + " m³/m². Preparo em betoneira e junta média real de 10 mm. " + referencia
				)
			)
		);
	}

	private BigDecimal fatorPerda(Material material) {
		return BigDecimal.ONE.add(material.percentualPerda().divide(CEM, 4, RoundingMode.HALF_UP));
	}
}
