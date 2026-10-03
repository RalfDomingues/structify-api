package io.github.ralfdomingues.structify.dominio.regratecnica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.Map;
import java.util.List;

/** Regra NBR 6120 para ações lineares de paredes de alvenaria. */
public final class RegraCargaLinearAlvenaria {
	public static final String CODIGO = "CARGA_LINEAR_PAREDE_001";
	public static final String VERSAO = "2.4.0";
	private static final String NOME = "Ação linear preliminar da parede sobre eventual viga";
	private static final String FONTE = "ABNT NBR 6120:2019, Tabela 2 — Alvenarias, p. 11, coluna sem revestimento";
	private static final String REFERENCIA_ATUAL = "Melo (2013), Equação 13, apresenta a relação q_PAR = q_p x H_p. Os pesos por área desta versão vêm da ABNT NBR 6120:2019. A base documental local ainda não incorpora a Errata 1:2019, que deve ser conferida antes de uma declaração de conformidade final.";
	private static final String LIMITACOES = "Desconta a área das aberturas do peso próprio da alvenaria e representa o peso remanescente por ação uniforme equivalente. Aberturas sem posição informada são rateadas proporcionalmente entre painéis. A distribuição real junto aos vãos e o peso das vergas/contravergas exigem análise própria. Considera parede sem revestimento. Seleciona a espessura publicada mais próxima; abaixo ou acima da faixa usa, respectivamente, o menor ou o maior valor disponível. Não interpola coeficientes, não dimensiona nem verifica a parede ou a viga e não comprova conformidade normativa completa.";
	private final CalculadoraAcaoAlvenariaPorTrecho calculadora = new CalculadoraAcaoAlvenariaPorTrecho();
	private static final Map<ChaveCarga, BigDecimal> PESOS_POR_AREA = Map.ofEntries(
		Map.entry(new ChaveCarga(Material.BLOCO_CERAMICO, new BigDecimal("0.09")), new BigDecimal("0.7")),
		Map.entry(new ChaveCarga(Material.BLOCO_CERAMICO, new BigDecimal("0.115")), new BigDecimal("0.9")),
		Map.entry(new ChaveCarga(Material.BLOCO_CERAMICO, new BigDecimal("0.14")), new BigDecimal("1.1")),
		Map.entry(new ChaveCarga(Material.BLOCO_CERAMICO, new BigDecimal("0.19")), new BigDecimal("1.4")),
		Map.entry(new ChaveCarga(Material.BLOCO_CONCRETO, new BigDecimal("0.065")), new BigDecimal("1.0")),
		Map.entry(new ChaveCarga(Material.BLOCO_CONCRETO, new BigDecimal("0.09")), new BigDecimal("1.1")),
		Map.entry(new ChaveCarga(Material.BLOCO_CONCRETO, new BigDecimal("0.115")), new BigDecimal("1.3")),
		Map.entry(new ChaveCarga(Material.BLOCO_CONCRETO, new BigDecimal("0.14")), new BigDecimal("1.4")),
		Map.entry(new ChaveCarga(Material.BLOCO_CONCRETO, new BigDecimal("0.19")), new BigDecimal("1.8"))
	);

	public ResultadoRegraTecnica avaliar(Parede parede, Material material) {
		return avaliar(parede, material, List.of());
	}

	public ResultadoRegraTecnica avaliar(Parede parede, Material material, List<Abertura> aberturas) {
		ReferenciaPeso referencia = localizarReferenciaPeso(material, parede.espessura());
		if (referencia == null) {
			return new ResultadoRegraTecnica(CODIGO, NOME, NivelResultadoRegra.ALERTA, false,
				"A ação linear não foi calculada porque a espessura informada não possui peso por área explícito na tabela para o material selecionado.",
				null, "kN/m", null, FONTE, LIMITACOES, VERSAO,
				"A geometria continua válida no sandbox; somente esta regra fica sem resultado para o material selecionado.",
				"Espessuras disponíveis: " + espessurasCobertas(material) + ".", REFERENCIA_ATUAL,
				"NÃO APLICÁVEL", "NÃO VERIFICADO", "Ação permanente linear média",
				"Parede como carga sobre eventual viga", "Comprimento total da parede",
				"SOLICITAÇÃO — PARCELA DO PESO PRÓPRIO DA VEDAÇÃO");
		}

		BigDecimal areaLiquida = calculadora.areaLiquida(parede, aberturas,
			BigDecimal.ZERO, parede.comprimento());
		BigDecimal cargaLinear = calculadora.acaoMedia(parede, aberturas,
			referencia.pesoPorArea(), BigDecimal.ZERO, parede.comprimento());
		boolean exata = referencia.diferenca().signum() == 0;
		String informada = emCentimetros(parede.espessura());
		String publicada = emCentimetros(referencia.espessura());
		return new ResultadoRegraTecnica(CODIGO, NOME,
			NivelResultadoRegra.INFORMACAO, true,
			exata ? "Ação linear preliminar calculada para a combinação exata coberta pela NBR 6120."
				: "Ação linear preliminar: espessura informada " + informada
					+ " cm; referência normativa mais próxima " + publicada + " cm.",
			cargaLinear, "kN/m",
			"Espessura informada = " + informada + " cm; espessura de referência = " + publicada
				+ " cm; diferença = " + emCentimetros(referencia.diferenca())
				+ " cm. Gk = q_p × A_líquida = " + referencia.pesoPorArea().toPlainString()
				+ " kN/m² × " + areaLiquida.toPlainString() + " m²; q_equiv = Gk / "
				+ parede.comprimento().toPlainString() + " m. A_líquida desconta as aberturas.",
			FONTE, LIMITACOES, VERSAO,
			exata ? "O valor representa apenas uma ação permanente linear preliminar da parede sobre eventual viga; não é capacidade resistente nem dimensionamento."
				: "O valor é uma aproximação pela referência discreta mais próxima, não uma interpolação. Não representa capacidade resistente nem dimensionamento.",
			exata ? "A combinação de material e espessura possui peso por área explícito na Tabela 2 da ABNT NBR 6120:2019."
				: "A espessura informada de " + informada + " cm foi associada a " + publicada
					+ " cm, referência disponível mais próxima; valores fora da faixa usam o limite correspondente.",
			REFERENCIA_ATUAL, exata ? "APLICÁVEL COM REFERÊNCIA EXATA" : "APLICÁVEL POR APROXIMAÇÃO",
			"NÃO VERIFICADO", "Ação permanente linear média", "Parede como carga sobre eventual viga",
			"Comprimento total da parede", "SOLICITAÇÃO — PARCELA DO PESO PRÓPRIO DA VEDAÇÃO");
	}

	private ReferenciaPeso localizarReferenciaPeso(Material material, BigDecimal espessura) {
		return PESOS_POR_AREA.entrySet().stream().filter(entry -> entry.getKey().material() == material)
			.map(entry -> new ReferenciaPeso(entry.getKey().espessura(), entry.getValue(),
				entry.getKey().espessura().subtract(espessura).abs()))
			.sorted(Comparator.comparing(ReferenciaPeso::diferenca)
				.thenComparing(ReferenciaPeso::espessura, Comparator.reverseOrder()))
			.findFirst().orElse(null);
	}

	public BigDecimal pesoPorAreaNominal(Parede parede, Material material) {
		ReferenciaPeso referencia = localizarReferenciaPeso(material, parede.espessura());
		return referencia == null ? null : referencia.pesoPorArea();
	}

	private String emCentimetros(BigDecimal metros) {
		return metros.multiply(new BigDecimal("100")).stripTrailingZeros().toPlainString().replace('.', ',');
	}

	private String espessurasCobertas(Material material) {
		return material == Material.BLOCO_CONCRETO
			? "6,5 cm, 9 cm, 11,5 cm, 14 cm e 19 cm"
			: "9 cm, 11,5 cm, 14 cm e 19 cm";
	}

	private record ChaveCarga(Material material, BigDecimal espessura) { }
	private record ReferenciaPeso(BigDecimal espessura, BigDecimal pesoPorArea, BigDecimal diferenca) { }
}
