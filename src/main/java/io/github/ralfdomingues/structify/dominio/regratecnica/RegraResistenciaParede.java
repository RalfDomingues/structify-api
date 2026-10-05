package io.github.ralfdomingues.structify.dominio.regratecnica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.ComposicaoMadeiraTradicional;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Estima compressão axial de um metro de vedação com perfis experimentais de referência. */
public final class RegraResistenciaParede {
	public static final String CODIGO = "RESISTENCIA_PAREDE_001";
	private static final BigDecimal FATOR_PAREDE_PRISMA = new BigDecimal("0.70");
	private static final BigDecimal GAMMA_ALVENARIA = new BigDecimal("3.0");
	private static final BigDecimal GAMMA_PERMANENTE = new BigDecimal("1.40");
	private static final BigDecimal LIMITE_ESBELTEZ_REFERENCIA = new BigDecimal("30");
	private static final BigDecimal DENOMINADOR_ESBELTEZ = new BigDecimal("40");
	private static final BigDecimal FC0K_C14 = new BigDecimal("16");
	private static final BigDecimal E005_C14_GPA = new BigDecimal("4.7");
	private final CalculadoraLimiteAxialTabuas calculadoraTabuas = new CalculadoraLimiteAxialTabuas();
	private static final String FONTE_ESTUDO = "Oliveira et al. (2017), Edificacoes em alvenaria resistente na regiao metropolitana do Recife, Ambiente Construido 17(2), Tabelas 1, 5 e 6, DOI 10.1590/s1678-86212017000200152";
	private static final String FONTE_MODELO = "ABNT NBR 16868-1:2020, itens 6.2.2.3, 8.8.3 (Tabela 7, edificio tipo 2), 10.1.2 e 11.2.1; ABNT NBR 6120:2019, Tabela 2; " + FONTE_ESTUDO;

	public ResultadoRegraTecnica avaliar(Parede parede, Material material, BigDecimal cargaLinearCaracteristica) {
		if (cargaLinearCaracteristica == null || cargaLinearCaracteristica.signum() < 0) {
			return incompleto(parede, material, "A carga linear caracteristica da vedacao nao esta disponivel.");
		}
		if (material != Material.TABUA_E_MATA_JUNTA) {
			return avaliarAlvenaria(parede, material, cargaLinearCaracteristica);
		}
		return avaliarMadeira(parede, cargaLinearCaracteristica);
	}

	private ResultadoRegraTecnica avaliarMadeira(Parede parede, BigDecimal cargaLinear) {
		// Faixa íntegra de 1 m: apenas as tábuas verticais resistem; mata-juntas entram na ação.
		BigDecimal espessuraTabua = ComposicaoMadeiraTradicional.parametros(parede).espessuraTabua();
		var calculo = calculadoraTabuas.calcular(parede.altura(), espessuraTabua, FC0K_C14, E005_C14_GPA);
		BigDecimal limite = calculo.limiteTeoricoKNPorM().setScale(4, RoundingMode.HALF_UP);
		BigDecimal esbeltez = calculo.esbeltez();
		boolean foraFaixaNormativa = esbeltez.compareTo(new BigDecimal("140")) > 0;
		String fonte = "ABNT NBR 7190-1:2022, Tabela 3 (C14: fc0,k = 16 MPa; E0,05 = 4,7 GPa), itens 6.3.3 e 6.5.3; fórmula clássica de Euler para barra biarticulada.";
		String memoria = "Faixa íntegra de 1 m com tábuas verticais de "
			+ espessuraTabua.multiply(new BigDecimal("100")).stripTrailingZeros().toPlainString()
			+ " cm do mesmo perfil usado no inventário, sem contribuição resistente das mata-juntas. "
			+ "A = 1 x t = " + calculo.areaM2PorM() + " m²/m; Imin = 1 x t³/12 = "
			+ calculo.inerciaM4PorM() + " m⁴/m; Nseção,k = A x fc0,k = "
			+ calculo.limiteSecaoKNPorM() + " kN/m; "
			+ "NEuler,k = pi² x E0,05 x Imin / H² = " + calculo.limiteEulerKNPorM() + " kN/m; "
			+ "limite teórico = min(Nseção,k, NEuler,k) = " + limite + " kN/m. "
			+ "Gk = " + cargaLinear + " kN/m, incluindo o peso das mata-juntas. "
			+ "Esbeltez geométrica H/(t/raiz(12)) = " + esbeltez + " (limite normativo 140). "
			+ "Espessura informada " + parede.espessura() + " m: bitola física proporcional à referência de 10 cm de parede e tábua de 2,5 cm.";
		String ressalva = "Estimativa mecânica característica condicionada a cada tábua apoiar-se no baldrame e ter translação lateral impedida no topo e na base, com rotação livre. "
			+ (foraFaixaNormativa ? "A esbeltez supera 140: " : "Os vínculos ainda não foram comprovados: ")
			+ "o resultado não é resistência de cálculo da NBR 7190 nem aprovação da parede. "
			+ "Sem vínculos confirmados, o limite real pode ser menor; aberturas, continuidade, excentricidade, flexão lateral, ligações e apoio não foram verificados.";
		return new ResultadoRegraTecnica(CODIGO, "Limite axial teórico da vedação de tábuas",
			NivelResultadoRegra.INFORMACAO, true,
			"Gk " + cargaLinear + " kN/m; limite elástico teórico " + limite + " kN/m.",
			limite, "kN/m", memoria, fonte, ressalva, "2.1.0",
			"Comparação característica de peso próprio e flambagem elástica de uma faixa íntegra hipoteticamente apoiada.",
			"Perfil C14 didático e tábuas biarticuladas sem travamento intermediário; apoios ainda não comprovados.",
			fonte, "MODELO TEORICO CONDICIONAL", "NAO_VERIFICADO",
			"Limite axial elástico característico por metro", perfil(parede, Material.TABUA_E_MATA_JUNTA),
			"Faixa íntegra de 1 m da vedação", "RESISTENCIA — MODELO MECANICO CONDICIONAL");
	}

	private ResultadoRegraTecnica avaliarAlvenaria(Parede parede, Material material, BigDecimal cargaLinear) {
		// As cargas características são de prismas de bloco de 9 cm sem revestimento.
		// A tensão do perfil é mantida constante ao variar a seção: hipótese didática, não ensaio dos demais blocos.
		BigDecimal comprimentoBloco = material == Material.BLOCO_CERAMICO
			? new BigDecimal("0.19") : new BigDecimal("0.39");
		BigDecimal cargaPrisma = material == Material.BLOCO_CERAMICO
			? new BigDecimal("21.70") : new BigDecimal("67.30");
		BigDecimal areaPrisma = new BigDecimal("0.09").multiply(comprimentoBloco);
		BigDecimal fpk = cargaPrisma.divide(areaPrisma.multiply(new BigDecimal("1000")), 12, RoundingMode.HALF_UP);
		BigDecimal fk = fpk.multiply(FATOR_PAREDE_PRISMA);
		BigDecimal resistenciaBruta = fk.multiply(parede.espessura()).multiply(new BigDecimal("1000"))
			.setScale(4, RoundingMode.HALF_UP);
		BigDecimal lambda = parede.altura().divide(parede.espessura(), 12, RoundingMode.HALF_UP);
		BigDecimal solicitacao = cargaLinear.multiply(GAMMA_PERMANENTE).setScale(4, RoundingMode.HALF_UP);
		boolean dentroFaixa = lambda.compareTo(LIMITE_ESBELTEZ_REFERENCIA) <= 0;
		BigDecimal limite = null;
		BigDecimal redutor = null;
		if (dentroFaixa) {
			BigDecimal razao = lambda.divide(DENOMINADOR_ESBELTEZ, 12, RoundingMode.HALF_UP);
			redutor = BigDecimal.ONE.subtract(razao.pow(3));
			limite = resistenciaBruta.multiply(redutor).divide(GAMMA_ALVENARIA, 4, RoundingMode.HALF_UP);
		}
		String memoria = "Perfil experimental adotado: carga caracteristica do prisma " + cargaPrisma
			+ " kN / area bruta (0,09 m x " + comprimentoBloco + " m) = fpk "
			+ fpk.setScale(4, RoundingMode.HALF_UP) + " MPa; fk = 0,70 x fpk = "
			+ fk.setScale(4, RoundingMode.HALF_UP) + " MPa. Espessura da parede "
			+ parede.espessura() + " m; altura efetiva conservadora igual a altura informada "
			+ parede.altura() + " m; lambda = " + lambda.setScale(2, RoundingMode.HALF_UP)
			+ "; NRk,bruta = 1000 x espessura x fk = " + resistenciaBruta + " kN/m."
			+ (dentroFaixa ? " R = 1 - (lambda/40)^3 = " + redutor.setScale(4, RoundingMode.HALF_UP)
				+ "; NRd = NRk,bruta x R / 3 = " + limite + " kN/m."
				: " A esbeltez excede 30; NRd nao e formado pelo procedimento simplificado.")
			+ " NEd = 1,40 x Gk = 1,40 x " + cargaLinear + " = " + solicitacao + " kN/m.";
		String ressalva = "Modelo axial preliminar por faixa integra de 1 m, sem revestimento, com perfil de prisma ensaiado de 9 cm adotado para a familia de blocos. A mudanca de espessura altera area e esbeltez, mas a resistencia do produto real, excentricidade, aberturas, ligacoes e cargas recebidas acima da vedacao nao estao comprovadas por este par."
			+ (dentroFaixa ? "" : " A esbeltez ultrapassa 30; o valor exibido e apenas a resistencia bruta de referencia, sem reducao de esbeltez nem classificacao como capacidade de calculo.");
		return new ResultadoRegraTecnica(CODIGO, "Compressao axial preliminar da vedacao",
			NivelResultadoRegra.INFORMACAO, true,
			"Solicitacao de calculo " + solicitacao + " kN/m; " + (dentroFaixa
				? "resistencia axial de calculo do perfil " + limite
				: "resistencia axial bruta de referencia " + resistenciaBruta) + " kN/m.",
			dentroFaixa ? limite : resistenciaBruta, "kN/m", memoria, FONTE_MODELO, ressalva, "2.0.0",
			"Estimativa da compressao axial uniforme causada pelo peso proprio do perfil de referencia.",
			"Perfil experimental adotado; espessura geometrica informada aplicada a area e esbeltez.",
			FONTE_MODELO, dentroFaixa ? "ESTIMATIVA PARAMETRICA" : "REFERENCIA BRUTA FORA DA FAIXA DE ESBELTEZ",
			"NAO_VERIFICADO", dentroFaixa ? "Resistencia axial de calculo por metro" : "Resistencia axial bruta de referencia por metro", perfil(parede, material),
			"Faixa integra de 1 m da vedacao", "RESISTENCIA — PERFIL AXIAL PRELIMINAR");
	}

	private ResultadoRegraTecnica incompleto(Parede parede, Material material, String motivo) {
		return new ResultadoRegraTecnica(CODIGO, "Resistencia da vedacao",
			NivelResultadoRegra.ATENCAO, false, motivo, null, "kN/m", motivo, fonte(material),
			limitacoes(material), "1.1.0", "Os dados atuais nao permitem formar um limite resistente compativel.", motivo,
			fonte(material), "DADOS INSUFICIENTES", "NAO_VERIFICADO",
			"Capacidade resistente da vedacao", perfil(parede, material), "Base da vedacao",
			"RESISTENCIA — DADOS INSUFICIENTES");
	}

	private String perfil(Parede parede, Material material) {
		String espessuraCm = parede.espessura().multiply(new BigDecimal("100"))
			.stripTrailingZeros().toPlainString().replace('.', ',');
		return switch (material) {
			case BLOCO_CERAMICO -> "Parede de blocos ceramicos; espessura geometrica " + espessuraCm + " cm";
			case BLOCO_CONCRETO -> "Parede de blocos de concreto; espessura geometrica " + espessuraCm + " cm";
			case TABUA_E_MATA_JUNTA -> "Vedacao de tabuas e mata-juntas da Casa de Araucaria";
		};
	}

	private String fonte(Material material) {
		return switch (material) {
			case BLOCO_CERAMICO -> "ABNT NBR 15270-1:2023, requisitos de resistencia a compressao de blocos de vedacao com furos horizontais";
			case BLOCO_CONCRETO -> "ABNT NBR 6136, classe C; SINAPI, composicoes 87447/87453 para bloco vazado de concreto 9 x 19 x 39 cm";
			case TABUA_E_MATA_JUNTA -> "ABNT NBR 7190-1:2022, Tabela 3 e 6.3.3; Batista (2007), secao de tabua da Casa de Araucaria";
		};
	}

	private String limitacoes(Material material) {
		return material == Material.TABUA_E_MATA_JUNTA
			? "Sem limite numerico: as tabuas de fechamento nao sao tratadas como parede estrutural. A resistencia das pecas do caminho de cargas e verificada separadamente."
			: "Sem limite numerico: fbk caracteriza a unidade, nao a parede acabada. Exibir um valor exigiria dados do conjunto e um modelo resistente aplicavel.";
	}
}
