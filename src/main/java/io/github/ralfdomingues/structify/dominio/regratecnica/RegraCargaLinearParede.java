package io.github.ralfdomingues.structify.dominio.regratecnica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.List;
import java.util.Comparator;

/**
 * Calcula a ação linear preliminar de uma parede apoiada sobre eventual viga.
 *
 * Fonte dos pesos por área: ABNT NBR 6120:2019, Tabela 2, coluna sem revestimento.
 * A relação q_PAR = q_p x H_p também é apresentada por Melo (2013), Equação 13.
 *
 * Limitação: usa somente combinações discretas publicadas, sem interpolação. Não
 * desconta aberturas e não dimensiona nem verifica a parede ou a viga.
 */
public class RegraCargaLinearParede {
	private final CalculadoraAcaoLinearMadeira calculadoraMadeira = new CalculadoraAcaoLinearMadeira();

	public static final String CODIGO = "CARGA_LINEAR_PAREDE_001";
	public static final String VERSAO = "2.3.0";
	private static final String NOME = "Ação linear preliminar da parede sobre eventual viga";
	private static final String FONTE = "ABNT NBR 6120:2019, Tabela 2 — Alvenarias, p. 11, coluna sem revestimento";
	private static final String REFERENCIA_ATUAL = "Melo (2013), Equação 13, apresenta a relação q_PAR = q_p x H_p. Os pesos por área desta versão vêm da ABNT NBR 6120:2019. A base documental local ainda não incorpora a Errata 1:2019, que deve ser conferida antes de uma declaração de conformidade final.";
	private static final String LIMITACOES = "Não desconta aberturas e considera parede sem revestimento. Seleciona a espessura publicada mais próxima; abaixo ou acima da faixa usa, respectivamente, o menor ou o maior valor disponível. Não interpola coeficientes, não dimensiona nem verifica a parede ou a viga e não comprova conformidade normativa completa.";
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
		if (material == Material.TABUA_E_MATA_JUNTA) {
			CalculadoraAcaoLinearMadeira.ResultadoAcaoLinearMadeira calculo = calculadoraMadeira.calcular(parede, aberturas);
			return new ResultadoRegraTecnica(
				"CARGA_LINEAR_MADEIRA_001",
				"Ação linear média do peso próprio da parede de madeira",
				NivelResultadoRegra.INFORMACAO,
				true,
				"Ação linear média calculada pelo peso próprio dos componentes instalados da composição de madeira.",
				calculo.acaoLinear(), "kN/m",
				"V tábuas = " + calculo.volumeTabuas() + " m³; V mata-juntas = " + calculo.volumeMataJuntas() +
					" m³; V total instalado da vedação = " +
					calculo.volumeTotal() + " m³; peso = V total × 5,3955 kN/m³ = " + calculo.pesoTotal() +
					" kN; ação linear média = peso / " + parede.comprimento().toPlainString() + " m = " +
					calculo.acaoLinear().toPlainString() + " kN/m.",
				"ABNT NBR 6120:2019, itens 5.2 e 5.3; Szucs e Batista (2007), Casa de Araucária; Batista (2007), sec. 3.5; IPT, ficha pinho-do-paraná",
				"Estimativa de peso próprio somente da vedação, não de resistência. Usa pinho-do-paraná a 5,3955 kN/m³ (densidade aparente de 550 kg/m³ a 15% de umidade). A seção da mata-junta de 6 x 1,2 cm é hipótese provisória tomada de outra variante. Vigas, pilares, barrotes e piso superior não estão nesta parcela; cada um requer cálculo separado.",
				"2.1.0",
				"O resultado representa a ação permanente média do peso da própria parede sobre eventual apoio. Não representa capacidade resistente ou dimensionamento.",
				"A tábua de 30 x 2,5 cm é descrita para a Casa de Araucária; a seção da mata-junta permanece hipótese provisória.",
				"A densidade aparente de 550 kg/m³ do pinho-do-paraná (IPT, a 15% de umidade) foi convertida por 9,81 m/s². Não determina classe resistente ou seção segura.",
				"APLICÁVEL COM HIPÓTESE GEOMÉTRICA", "NÃO VERIFICADO", "Ação permanente linear média",
				"Parede de madeira como carga sobre eventual viga", "Comprimento total da parede",
				"SOLICITAÇÃO — PARCELA DO PESO PRÓPRIO DA VEDAÇÃO"
			);
		}

		ReferenciaPeso referenciaPeso = localizarReferenciaPeso(material, parede.espessura());
		if (referenciaPeso == null) {
			return new ResultadoRegraTecnica(
				CODIGO, NOME, NivelResultadoRegra.ALERTA, false,
				"A ação linear não foi calculada porque a espessura informada não possui peso por área explícito na tabela para o material selecionado.",
				null, "kN/m", null, FONTE, LIMITACOES, VERSAO,
				"A geometria continua válida no sandbox; somente esta regra fica sem resultado para o material selecionado.",
				"Espessuras disponíveis: " + espessurasCobertas(material) + ".",
				REFERENCIA_ATUAL, "NÃO APLICÁVEL", "NÃO VERIFICADO", "Ação permanente linear média",
				"Parede como carga sobre eventual viga", "Comprimento total da parede",
				"SOLICITAÇÃO — PARCELA DO PESO PRÓPRIO DA VEDAÇÃO"
			);
		}

		BigDecimal cargaLinear = referenciaPeso.pesoPorArea().multiply(parede.altura()).setScale(2, RoundingMode.HALF_UP);
		boolean correspondenciaExata = referenciaPeso.diferenca().signum() == 0;
		String espessuraInformadaCm = emCentimetros(parede.espessura());
		String espessuraReferenciaCm = emCentimetros(referenciaPeso.espessura());
		return new ResultadoRegraTecnica(
			CODIGO, NOME, correspondenciaExata ? NivelResultadoRegra.INFORMACAO : NivelResultadoRegra.ATENCAO, true,
			correspondenciaExata
				? "Ação linear preliminar calculada para a combinação exata coberta pela NBR 6120."
				: "Ação linear preliminar aproximada pela espessura normativa mais próxima.",
			cargaLinear, "kN/m",
			"Espessura informada = " + espessuraInformadaCm + " cm; espessura de referência = " +
				espessuraReferenciaCm + " cm; diferença = " + emCentimetros(referenciaPeso.diferenca()) +
				" cm. q_PAR = q_p x H_p = " + referenciaPeso.pesoPorArea().toPlainString() +
				" kN/m² x " + parede.altura().toPlainString() + " m",
			FONTE, LIMITACOES, VERSAO,
			correspondenciaExata
				? "O valor representa apenas uma ação permanente linear preliminar da parede sobre eventual viga; não é capacidade resistente nem dimensionamento."
				: "O valor é uma aproximação pela referência discreta mais próxima, não uma interpolação. Não representa capacidade resistente nem dimensionamento.",
			correspondenciaExata
				? "A combinação de material e espessura possui peso por área explícito na Tabela 2 da ABNT NBR 6120:2019."
				: "A espessura informada de " + espessuraInformadaCm + " cm foi associada a " + espessuraReferenciaCm +
					" cm, referência disponível mais próxima; valores fora da faixa usam o limite correspondente.",
			REFERENCIA_ATUAL,
			correspondenciaExata ? "APLICÁVEL COM REFERÊNCIA EXATA" : "APLICÁVEL POR APROXIMAÇÃO",
			"NÃO VERIFICADO", "Ação permanente linear média",
			"Parede como carga sobre eventual viga", "Comprimento total da parede",
			"SOLICITAÇÃO — PARCELA DO PESO PRÓPRIO DA VEDAÇÃO"
		);
	}

	/** Retorna o peso nominal por area da mesma referencia discreta usada pela regra linear. */
	public BigDecimal pesoPorAreaNominal(Parede parede, Material material) {
		ReferenciaPeso referencia = localizarReferenciaPeso(material, parede.espessura());
		return referencia == null ? null : referencia.pesoPorArea();
	}

	private ReferenciaPeso localizarReferenciaPeso(Material material, BigDecimal espessura) {
		return PESOS_POR_AREA.entrySet().stream()
			.filter(entry -> entry.getKey().material() == material)
			.map(entry -> new ReferenciaPeso(
				entry.getKey().espessura(), entry.getValue(), entry.getKey().espessura().subtract(espessura).abs()))
			.sorted(Comparator.comparing(ReferenciaPeso::diferenca)
				.thenComparing(ReferenciaPeso::espessura, Comparator.reverseOrder()))
			.findFirst().orElse(null);
	}

	private String emCentimetros(BigDecimal metros) {
		return metros.multiply(new BigDecimal("100")).stripTrailingZeros().toPlainString().replace('.', ',');
	}

	private String espessurasCobertas(Material material) {
		return material == Material.BLOCO_CONCRETO
			? "6,5 cm, 9 cm, 11,5 cm, 14 cm e 19 cm"
			: "9 cm, 11,5 cm, 14 cm e 19 cm";
	}

	private record ChaveCarga(Material material, BigDecimal espessura) {
	}

	private record ReferenciaPeso(BigDecimal espessura, BigDecimal pesoPorArea, BigDecimal diferenca) {
	}
}
