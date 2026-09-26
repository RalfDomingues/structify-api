package io.github.ralfdomingues.structify.dominio.estimativa;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.estimativa.alvenaria.ComposicaoAlvenariaSinapi;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.ComposicaoMadeiraTradicional;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.InventarioVedacaoMadeira;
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
		return incluirAvisoEspessura(parede, material, estimativa);
	}

	public EstimativaMaterial estimarMadeira(Parede parede, Material material,
		InventarioVedacaoMadeira.Resultado inventario, String complementoMemoria) {
		EstimativaMaterial estimativa = composicaoMadeira.estimar(parede, material, inventario, complementoMemoria);
		return incluirAvisoEspessura(parede, material, estimativa);
	}

	private EstimativaMaterial incluirAvisoEspessura(Parede parede, Material material,
		EstimativaMaterial estimativa) {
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
		return estimarAlvenaria(areaLiquida, BigDecimal.ZERO, espessura, comVaos, material);
	}

	public EstimativaMaterial estimarAlvenaria(
		BigDecimal areaLiquida, BigDecimal areaElementosLocais, BigDecimal espessura,
		boolean comVaos, Material material
	) {
		BigDecimal areaAlvenaria = areaLiquida.subtract(areaElementosLocais).max(BigDecimal.ZERO);
		ComposicaoAlvenariaSinapi composicao = ComposicaoAlvenariaSinapi.selecionar(material, areaAlvenaria, comVaos);
		BigDecimal blocosCalculados = areaAlvenaria.multiply(composicao.blocosPorMetroQuadrado());
		BigDecimal blocosInteiros = blocosCalculados.setScale(0, RoundingMode.CEILING);
		BigDecimal argamassa = areaAlvenaria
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
			"Composição controlada por área de blocos, presença de vãos e bloco de 9 cm. Área de blocos = área líquida "
				+ areaLiquida.stripTrailingZeros().toPlainString() + " m² - projeção de vergas/contravergas "
				+ areaElementosLocais.stripTrailingZeros().toPlainString() + " m² = "
				+ areaAlvenaria.stripTrailingZeros().toPlainString() + " m². " + referencia,
			List.of(
				new EstimativaComponente(
					material == Material.BLOCO_CERAMICO ? "Blocos cerâmicos 9 x 19 x 19 cm" : "Blocos de concreto 9 x 19 x 39 cm",
					blocosInteiros,
					"un",
					"área de blocos x " + composicao.blocosPorMetroQuadrado().toPlainString() + " un/m² = " + blocosCalculados.setScale(4, RoundingMode.HALF_UP).toPlainString() + " un; arredondado para cima. O coeficiente SINAPI já considera perdas. " + referencia,
					"PERDA_INCORPORADA_NO_COEFICIENTE", null,
					"SINAPI, Caderno Técnico de Alvenaria de Vedação, critério de aferição: o consumo dos blocos considera perdas por entulho durante a execução e no transporte do material",
					"As perdas já integram o coeficiente de consumo dos blocos. Acréscimo adicional do Structify: 0%, para evitar contagem em duplicidade"
				),
				new EstimativaComponente(
					"Argamassa de assentamento 1:2:8",
					argamassaLitros,
					"L",
					argamassa.toPlainString() + " m³ totais = " + argamassaLitros.toPlainString() + " L; área de blocos x " + composicao.argamassaPorMetroQuadrado().toPlainString() + " m³/m². Argamassa de assentamento 1:2:8 (cimento, cal e areia), preparada em betoneira, com junta média real de 10 mm; não é concreto e não utiliza pedra/brita. " + referencia,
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
