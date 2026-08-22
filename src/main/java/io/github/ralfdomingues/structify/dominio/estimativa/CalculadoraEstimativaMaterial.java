package io.github.ralfdomingues.structify.dominio.estimativa;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.material.SistemaConstrutivo;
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
		EstimativaMaterial estimativa = composicaoMadeira.estimar(parede, aberturas, material);
		if (parede.espessura().compareTo(material.espessuraNominalMetros()) == 0) {
			return estimativa;
		}

		return new EstimativaMaterial(
			estimativa.codigoMaterial(), estimativa.nomeMaterial(), estimativa.quantidade(), estimativa.unidade(),
			estimativa.percentualPerda(), estimativa.memoriaCalculo(), estimativa.componentes(), true, "",
			"A espessura informada altera o volume geométrico, mas não redimensiona a composição fixa de madeira. " +
			"Os quantitativos continuam baseados na vedação nominal de " +
			material.espessuraNominalMetros().multiply(new BigDecimal("100")).stripTrailingZeros().toPlainString() + " cm."
		);
	}

	public EstimativaMaterial estimarAlvenaria(
		BigDecimal areaLiquida,
		BigDecimal espessura,
		boolean comVaos,
		Material material
	) {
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
		boolean espessuraCompativel = espessura.compareTo(ESPESSURA_ALVENARIA_CONTROLADA) == 0;
		String aviso = espessuraCompativel ? "" :
			"Estimativa teórica para uma camada do produto selecionado, que possui 9 cm de espessura nominal. " +
			"A espessura geométrica informada foi " + espessura.stripTrailingZeros().toPlainString() +
			" m; o sistema não presume parede dupla, revestimento ou outro arranjo construtivo.";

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
					"área líquida x " + composicao.blocosPorMetroQuadrado().toPlainString() + " un/m² = " + blocosCalculados.setScale(4, RoundingMode.HALF_UP).toPlainString() + " un; arredondado para cima. O coeficiente SINAPI já considera perdas. " + referencia,
					"PERDA_INCORPORADA_NO_COEFICIENTE", null,
					"SINAPI, Caderno Técnico de Alvenaria de Vedação, critério de aferição: o consumo dos blocos considera perdas por entulho durante a execução e no transporte do material",
					"As perdas já integram o coeficiente de consumo dos blocos. Acréscimo adicional do Structify: 0%, para evitar contagem em duplicidade"
				),
				new EstimativaComponente(
					"Argamassa de assentamento 1:2:8",
					argamassaLitros,
					"L",
					argamassa.toPlainString() + " m³ totais = " + argamassaLitros.toPlainString() + " L; área líquida x " + composicao.argamassaPorMetroQuadrado().toPlainString() + " m³/m². Argamassa de assentamento 1:2:8 (cimento, cal e areia), preparada em betoneira, com junta média real de 10 mm; não é concreto e não utiliza pedra/brita. " + referencia,
					"INFORMACAO_DESCONHECIDA", null,
					"A documentação consultada não confirmou separadamente perda incorporada no coeficiente de argamassa",
					"Nenhum percentual adicional é aplicado pelo Structify; a presença de perda no coeficiente publicado permanece não confirmada"
				)
			),
			true,
			"",
			aviso
		);
	}

}
