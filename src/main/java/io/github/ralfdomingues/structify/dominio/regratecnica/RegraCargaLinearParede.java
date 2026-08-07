package io.github.ralfdomingues.structify.dominio.regratecnica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

/**
 * Calcula a carga linear preliminar de uma parede apoiada sobre viga.
 *
 * Fonte: MELO (2013), cap. 3, página impressa 31 (página 39 do PDF),
 * Equação 13 e Tabela 8, adaptada de Giongo (2007).
 *
 * Limitação: usa apenas as combinações de material e espessura publicadas na
 * tabela. Não desconta aberturas e não dimensiona ou verifica a viga.
 */
public class RegraCargaLinearParede {

	public static final String CODIGO = "CARGA_LINEAR_PAREDE_001";
	public static final String VERSAO = "1.0.0";
	private static final String NOME = "Ação linear preliminar da parede sobre eventual viga";
	private static final String FONTE = "Melo (2013), cap. 3, p. 31, Equação 13 e Tabela 8, adaptada de Giongo (2007)";
	private static final String REFERENCIA_ATUAL = "ABNT NBR 6120:2019 (ações em edificações) e ABNT NBR 6118:2023 (estruturas de concreto). Essas edições atuais são relacionadas ao tema, mas não substituem nem validam automaticamente os coeficientes históricos usados pela regra.";
	private static final String LIMITACOES = "Não desconta aberturas ou revestimentos, não dimensiona nem verifica a parede ou a viga e não comprova conformidade normativa.";
	private static final Map<ChaveCarga, BigDecimal> CARGAS_POR_AREA = Map.of(
		new ChaveCarga(Material.BLOCO_CERAMICO, new BigDecimal("0.13")), new BigDecimal("220"),
		new ChaveCarga(Material.BLOCO_CERAMICO, new BigDecimal("0.23")), new BigDecimal("320"),
		new ChaveCarga(Material.BLOCO_CONCRETO, new BigDecimal("0.13")), new BigDecimal("220"),
		new ChaveCarga(Material.BLOCO_CONCRETO, new BigDecimal("0.23")), new BigDecimal("350")
	);

	public ResultadoRegraTecnica avaliar(Parede parede, Material material) {
		if (material == Material.TABUA_E_MATA_JUNTA) {
			return new ResultadoRegraTecnica(
				"ESCOPO_MADEIRA_001",
				"Escopo preliminar da parede de madeira",
				NivelResultadoRegra.ATENCAO,
				false,
				"O modelo considera uma armação autoportante com configuração fixa e fechamento em tábuas nas duas faces. Ainda não realiza verificação estrutural dos componentes.",
				null,
				"",
				null,
				"Escopo do MVP definido para vedação simplificada de madeira; respostas da supervisora registradas em 06/08/2026",
				"Usa valores fixos para fins quantitativos e considera fechamento em duas faces. Não verifica seções, ligações, contraventamento ou resistência. Light Wood Frame está fora do escopo.",
				"1.0.0",
				"O resultado descreve somente o alcance atual da composição de madeira; não é uma verificação estrutural.",
				"A regra de carga linear usa uma tabela exclusiva de alvenaria e, portanto, não é aplicável ao sistema de madeira.",
				"ABNT NBR 7190-1:2022 e ABNT NBR 16936:2023 são referências atuais relacionadas, mas o modelo tradicional não foi verificado integralmente por elas."
			);
		}

		BigDecimal cargaPorArea = localizarCargaPorArea(material, parede.espessura());

		if (cargaPorArea == null) {
			return new ResultadoRegraTecnica(
				CODIGO,
				NOME,
				NivelResultadoRegra.ALERTA,
				false,
				"A carga linear não foi calculada porque a fonte cobre apenas paredes de 13 cm ou 23 cm para o material selecionado.",
				null,
				"kgf/m",
				null,
				FONTE,
				LIMITACOES,
				VERSAO,
				"A ausência de valor evita extrapolar ou interpolar uma combinação que não consta na tabela histórica.",
				"A combinação de material e espessura informada não corresponde exatamente a 13 cm ou 23 cm na tabela.",
				REFERENCIA_ATUAL
			);
		}

		BigDecimal cargaLinear = cargaPorArea
			.multiply(parede.altura())
			.setScale(2, RoundingMode.HALF_UP);

		return new ResultadoRegraTecnica(
			CODIGO,
			NOME,
			NivelResultadoRegra.INFORMACAO,
			true,
			"Carga linear preliminar calculada para a combinação coberta pela fonte.",
			cargaLinear,
			"kgf/m",
			"q_PAR = q_p x H_p = " + cargaPorArea.toPlainString() + " kgf/m2 x " + parede.altura().toPlainString() + " m",
			FONTE,
			LIMITACOES,
			VERSAO,
			"O valor representa apenas uma ação permanente linear preliminar da parede sobre uma eventual viga; não é capacidade resistente nem dimensionamento.",
			"A combinação de material e espessura possui coeficiente explícito na Tabela 8 reproduzida por Melo (2013).",
			REFERENCIA_ATUAL
		);
	}

	private BigDecimal localizarCargaPorArea(Material material, BigDecimal espessura) {
		return CARGAS_POR_AREA.entrySet()
			.stream()
			.filter(entry -> entry.getKey().material() == material)
			.filter(entry -> entry.getKey().espessura().compareTo(espessura) == 0)
			.map(Map.Entry::getValue)
			.findFirst()
			.orElse(null);
	}

	private record ChaveCarga(Material material, BigDecimal espessura) {
	}
}
