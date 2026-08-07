package io.github.ralfdomingues.structify.dominio.estimativa;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.material.SistemaConstrutivo;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public class CalculadoraEstimativaMaterial {

	private static final BigDecimal ESPESSURA_ALVENARIA_CONTROLADA = new BigDecimal("0.09");
	private static final BigDecimal LITROS_POR_METRO_CUBICO = new BigDecimal("1000");
	private final ComposicaoMadeiraTradicional composicaoMadeira = new ComposicaoMadeiraTradicional();

	public EstimativaMaterial estimar(Parede parede, Material material) {
		if (material.sistemaConstrutivo() == SistemaConstrutivo.TABUA_E_MATA_JUNTA) {
			return estimarMadeira(parede, List.of(), material);
		}
		return estimarAlvenaria(parede.calcularArea(), parede.espessura(), false, material);
	}

	public EstimativaMaterial estimarMadeira(Parede parede, List<Abertura> aberturas, Material material) {
		return composicaoMadeira.estimar(parede, aberturas, material);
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
		BigDecimal argamassaLitros = argamassa
			.multiply(LITROS_POR_METRO_CUBICO)
			.stripTrailingZeros();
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
					argamassaLitros,
					"L",
					argamassa.toPlainString() + " m³ totais = " + argamassaLitros.toPlainString() + " L; área líquida x " + composicao.argamassaPorMetroQuadrado().toPlainString() + " m³/m². Argamassa de assentamento 1:2:8 (cimento, cal e areia), preparada em betoneira, com junta média real de 10 mm; não é concreto e não utiliza pedra/brita. " + referencia
				)
			)
		);
	}

}
