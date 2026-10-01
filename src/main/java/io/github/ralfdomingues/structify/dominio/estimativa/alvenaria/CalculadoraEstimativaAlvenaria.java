package io.github.ralfdomingues.structify.dominio.estimativa.alvenaria;

import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaComponente;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Estima os componentes controlados por área nas vedações de alvenaria. */
public final class CalculadoraEstimativaAlvenaria {
	private static final BigDecimal LITROS_POR_METRO_CUBICO = new BigDecimal("1000");

	public EstimativaMaterial estimar(BigDecimal areaLiquida, BigDecimal espessura,
		boolean comVaos, Material material) {
		return estimar(areaLiquida, BigDecimal.ZERO, espessura, comVaos, material);
	}

	public EstimativaMaterial estimar(BigDecimal areaLiquida, BigDecimal areaElementosLocais,
		BigDecimal espessura, boolean comVaos, Material material) {
		BigDecimal areaAlvenaria = areaLiquida.subtract(areaElementosLocais).max(BigDecimal.ZERO);
		ComposicaoAlvenariaSinapi composicao = ComposicaoAlvenariaSinapi.selecionar(material, areaAlvenaria, comVaos, espessura);
		BigDecimal blocosCalculados = areaAlvenaria.multiply(composicao.blocosPorMetroQuadrado());
		BigDecimal blocosInteiros = blocosCalculados.setScale(0, RoundingMode.CEILING);
		BigDecimal argamassa = areaAlvenaria.multiply(composicao.argamassaPorMetroQuadrado())
			.setScale(4, RoundingMode.HALF_UP);
		BigDecimal argamassaLitros = argamassa.multiply(LITROS_POR_METRO_CUBICO).stripTrailingZeros();
		String espessuraCm = espessura.multiply(new BigDecimal("100")).stripTrailingZeros().toPlainString().replace('.', ',');
		String referenciaCm = composicao.espessuraReferencia().multiply(new BigDecimal("100"))
			.stripTrailingZeros().toPlainString().replace('.', ',');
		String codigo = composicao.codigoSinapi().startsWith("01.PARE.")
			? "composição do caderno " + composicao.codigoSinapi() + " (sem código SIPCI numérico)"
			: "composição " + composicao.codigoSinapi();
		String referencia = "SINAPI, Caderno Alvenaria de vedação - Lote 1, " + codigo
			+ ", p. " + composicao.paginaImpressa();
		String criterioEspessura = "Espessura informada " + espessuraCm + " cm; referência de quantitativo "
			+ referenciaCm + " cm (bloco " + composicao.dimensoesBloco() + ").";

		return new EstimativaMaterial(
			material.codigo(), material.nome(), blocosInteiros, "un", BigDecimal.ZERO,
			"Composição escolhida por espessura publicada mais próxima, área de blocos e presença de vãos. "
				+ criterioEspessura + " Área de blocos = área líquida "
				+ areaLiquida.stripTrailingZeros().toPlainString() + " m² - projeção de vergas/contravergas "
				+ areaElementosLocais.stripTrailingZeros().toPlainString() + " m² = "
				+ areaAlvenaria.stripTrailingZeros().toPlainString() + " m². " + referencia,
			List.of(
				new EstimativaComponente(
					(material == Material.BLOCO_CERAMICO ? "Blocos cerâmicos " : "Blocos de concreto ") + composicao.dimensoesBloco(),
					blocosInteiros, "un",
					"área de blocos x " + composicao.blocosPorMetroQuadrado().toPlainString() + " un/m² = "
						+ blocosCalculados.setScale(4, RoundingMode.HALF_UP).toPlainString()
						+ " un; arredondado para cima. O coeficiente SINAPI já considera perdas. " + referencia,
					"PERDA_INCORPORADA_NO_COEFICIENTE", null,
					"SINAPI, Caderno Técnico de Alvenaria de Vedação, critério de aferição: o consumo dos blocos considera perdas por entulho durante a execução e no transporte do material",
					"As perdas já integram o coeficiente de consumo dos blocos. Acréscimo adicional do Structify: 0%, para evitar contagem em duplicidade"),
				new EstimativaComponente(
					"Argamassa de assentamento 1:2:8", argamassaLitros, "L",
					argamassa.toPlainString() + " m³ totais = " + argamassaLitros.toPlainString()
						+ " L; área de blocos x " + composicao.argamassaPorMetroQuadrado().toPlainString()
						+ " m³/m². Argamassa de assentamento 1:2:8 (cimento, cal e areia), preparada em betoneira, com junta média real de 10 mm; não é concreto e não utiliza pedra/brita. " + referencia,
					"INFORMACAO_DESCONHECIDA", null,
					"A documentação consultada não confirmou separadamente perda incorporada no coeficiente de argamassa",
					"Nenhum percentual adicional é aplicado pelo Structify; a presença de perda no coeficiente publicado permanece não confirmada")),
			true, "", "");
	}
}
