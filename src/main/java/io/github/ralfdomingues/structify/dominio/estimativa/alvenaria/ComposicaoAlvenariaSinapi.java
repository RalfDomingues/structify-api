package io.github.ralfdomingues.structify.dominio.estimativa.alvenaria;

import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.util.Arrays;

/**
 * Composicoes controladas do Caderno Tecnico SINAPI do Grupo Alvenaria de
 * vedacao - Lote 1. O recorte adota argamassa 1:2:8 com preparo em betoneira.
 * Os coeficientes de blocos ja consideram perdas por entulho e transporte.
 */
public enum ComposicaoAlvenariaSinapi {

	CONCRETO_MENOR_6_SEM_VAOS(Material.BLOCO_CONCRETO, true, false, "87447", "15", new BigDecimal("13.3500"), new BigDecimal("0.0088")),
	CONCRETO_MAIOR_IGUAL_6_SEM_VAOS(Material.BLOCO_CONCRETO, false, false, "87453", "33", new BigDecimal("13.3500"), new BigDecimal("0.0088")),
	CONCRETO_MENOR_6_COM_VAOS(Material.BLOCO_CONCRETO, true, true, "87459", "51", new BigDecimal("13.6000"), new BigDecimal("0.0088")),
	CONCRETO_MAIOR_IGUAL_6_COM_VAOS(Material.BLOCO_CONCRETO, false, true, "87465", "69", new BigDecimal("13.6000"), new BigDecimal("0.0088")),
	CERAMICO_MENOR_6_SEM_VAOS(Material.BLOCO_CERAMICO, true, false, "87495", "159", new BigDecimal("27.9300"), new BigDecimal("0.0098")),
	CERAMICO_MAIOR_IGUAL_6_SEM_VAOS(Material.BLOCO_CERAMICO, false, false, "87503", "183", new BigDecimal("27.9300"), new BigDecimal("0.0098")),
	CERAMICO_MENOR_6_COM_VAOS(Material.BLOCO_CERAMICO, true, true, "87511", "207", new BigDecimal("28.3100"), new BigDecimal("0.0098")),
	CERAMICO_MAIOR_IGUAL_6_COM_VAOS(Material.BLOCO_CERAMICO, false, true, "87519", "231", new BigDecimal("28.3100"), new BigDecimal("0.0098"));

	private static final BigDecimal LIMITE_AREA = new BigDecimal("6.00");

	private final Material material;
	private final boolean areaMenorQueSeis;
	private final boolean comVaos;
	private final String codigoSinapi;
	private final String paginaImpressa;
	private final BigDecimal blocosPorMetroQuadrado;
	private final BigDecimal argamassaPorMetroQuadrado;

	ComposicaoAlvenariaSinapi(
		Material material,
		boolean areaMenorQueSeis,
		boolean comVaos,
		String codigoSinapi,
		String paginaImpressa,
		BigDecimal blocosPorMetroQuadrado,
		BigDecimal argamassaPorMetroQuadrado
	) {
		this.material = material;
		this.areaMenorQueSeis = areaMenorQueSeis;
		this.comVaos = comVaos;
		this.codigoSinapi = codigoSinapi;
		this.paginaImpressa = paginaImpressa;
		this.blocosPorMetroQuadrado = blocosPorMetroQuadrado;
		this.argamassaPorMetroQuadrado = argamassaPorMetroQuadrado;
	}

	public static ComposicaoAlvenariaSinapi selecionar(Material material, BigDecimal areaLiquida, boolean comVaos) {
		boolean areaMenorQueSeis = areaLiquida.compareTo(LIMITE_AREA) < 0;
		return Arrays.stream(values())
			.filter(composicao -> composicao.material == material)
			.filter(composicao -> composicao.areaMenorQueSeis == areaMenorQueSeis)
			.filter(composicao -> composicao.comVaos == comVaos)
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Não existe composição SINAPI controlada para o material informado"));
	}

	public String codigoSinapi() {
		return codigoSinapi;
	}

	public String paginaImpressa() {
		return paginaImpressa;
	}

	public BigDecimal blocosPorMetroQuadrado() {
		return blocosPorMetroQuadrado;
	}

	public BigDecimal argamassaPorMetroQuadrado() {
		return argamassaPorMetroQuadrado;
	}
}
