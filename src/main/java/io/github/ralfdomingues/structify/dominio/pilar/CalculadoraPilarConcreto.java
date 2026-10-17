package io.github.ralfdomingues.structify.dominio.pilar;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga;
import io.github.ralfdomingues.structify.dominio.viga.ParcelaCargaViga;
import io.github.ralfdomingues.structify.dominio.viga.ResultadoViga;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * PILAR-GEO-001. Fontes: Melo (2013), equações 16 e 17 e apêndice A;
 * ABNT NBR 8681:2003, versão corrigida 2004, 5.1.3 e tabelas 1 e 4;
 * ABNT NBR 6118:2023, 13.2.3; ABNT NBR 6120:2019, Tabela 1.
 */
public class CalculadoraPilarConcreto {
	private final CalculadoraResistenciaCompressaoConcreto calculadoraResistencia =
		new CalculadoraResistenciaCompressaoConcreto();

	private static final BigDecimal PESO_ESPECIFICO_CONCRETO = new BigDecimal("25");
	private static final BigDecimal GAMMA_CONCRETO_MOLDADO_LOCAL = new BigDecimal("1.35");
	private static final BigDecimal GAMMA_ACAO_GERAL = new BigDecimal("1.50");
	private static final BigDecimal AREA_MINIMA = new BigDecimal("0.0360");
	private static final BigDecimal DIMENSAO_USUAL = new BigDecimal("0.19");
	private static final BigDecimal DIMENSAO_EXCEPCIONAL_MINIMA = new BigDecimal("0.14");
	private static final BigDecimal MODULO_CONSTRUTIVO = new BigDecimal("0.01");
	private static final BigDecimal KGF_CM2_PARA_KN_M2 = new BigDecimal("98.0665");
	private static final Map<String, BigDecimal> SIGMA_ID = Map.of(
		"20", new BigDecimal("203"), "25", new BigDecimal("233"), "30", new BigDecimal("263"),
		"35", new BigDecimal("293"), "40", new BigDecimal("322"), "45", new BigDecimal("352"),
		"50", new BigDecimal("382"));
	private static final Map<String, BigDecimal> CORRECAO_POSICAO = Map.of(
		"INTERMEDIARIO", new BigDecimal("1.5"), "EXTREMIDADE", new BigDecimal("2.0"),
		"CANTO", new BigDecimal("4.0"));

	public ResultadoPilar calcular(EntradaPilar entrada, ResultadoViga viga) {
		return calcular(entrada, List.of(viga));
	}

	public ResultadoPilar calcular(EntradaPilar entrada, List<ResultadoViga> vigas) {
		if (vigas == null || vigas.isEmpty())
			throw new AnaliseGeometricaInvalidaException("O pilar exige ao menos uma viga conectada");
		ResultadoViga vigaReferencia = vigas.getFirst();
		List<AcaoCaracteristicaPilar> acoes = new ArrayList<>();
		for (ResultadoViga viga : vigas) {
			if (viga.fck().compareTo(vigaReferencia.fck()) != 0)
				throw new AnaliseGeometricaInvalidaException("As vigas conectadas ao mesmo pilar devem usar a mesma classe de concreto");
			for (ParcelaCargaViga parcela : viga.parcelasCarga()) {
				BigDecimal reacaoCaracteristica = parcela.valor().multiply(viga.vao())
					.divide(new BigDecimal("2"), 8, RoundingMode.HALF_UP);
				String sufixoCodigo = vigas.size() == 1 ? "" : "_VIGA_" + (vigas.indexOf(viga) + 1);
				String sufixoDescricao = vigas.size() == 1 ? "" : " - viga conectada " + (vigas.indexOf(viga) + 1);
				acoes.add(new AcaoCaracteristicaPilar(parcela.codigo() + sufixoCodigo,
					parcela.descricao() + sufixoDescricao, reacaoCaracteristica, parcela.natureza()));
			}
		}
		return calcular(entrada, vigaReferencia.fck(), acoes);
	}

	public ResultadoPilar calcular(EntradaPilar entrada, BigDecimal fck, List<AcaoCaracteristicaPilar> acoes) {
		if (acoes == null || acoes.isEmpty())
			throw new AnaliseGeometricaInvalidaException("O pilar exige ao menos uma ação conectada");
		validar(entrada, fck);
		BigDecimal menorDimensao = entrada.menorDimensao() == null ? DIMENSAO_USUAL : entrada.menorDimensao();
		BigDecimal gammaN = calcularGammaN(menorDimensao);
		BigDecimal gammaCorrecao = CORRECAO_POSICAO.get(entrada.posicao());
		BigDecimal sigma = SIGMA_ID.get(fck.stripTrailingZeros().toPlainString()).multiply(KGF_CM2_PARA_KN_M2);

		List<ParcelaSolicitacaoPilar> parcelas = new ArrayList<>();
		BigDecimal solicitacaoViga = BigDecimal.ZERO;
		for (AcaoCaracteristicaPilar acao : acoes) {
			BigDecimal gamma = acao.codigo().startsWith("PESO_PROPRIO_VIGA")
				? GAMMA_CONCRETO_MOLDADO_LOCAL : GAMMA_ACAO_GERAL;
			BigDecimal valorCalculo = acao.valorCaracteristico().multiply(gamma);
			solicitacaoViga = solicitacaoViga.add(valorCalculo);
			parcelas.add(new ParcelaSolicitacaoPilar(acao.codigo(), acao.descricao(),
				acao.valorCaracteristico(), gamma, valorCalculo, "kN"));
		}

		BigDecimal areaAdotada = AREA_MINIMA;
		BigDecimal areaTeorica = BigDecimal.ZERO;
		BigDecimal pesoProprio = BigDecimal.ZERO;
		BigDecimal solicitacaoTotal = BigDecimal.ZERO;
		for (int iteracao = 0; iteracao < 20; iteracao++) {
			pesoProprio = areaAdotada.multiply(entrada.alturaLivre()).multiply(PESO_ESPECIFICO_CONCRETO);
			solicitacaoTotal = solicitacaoViga.add(pesoProprio.multiply(GAMMA_CONCRETO_MOLDADO_LOCAL)).multiply(gammaN);
			areaTeorica = solicitacaoTotal.multiply(gammaCorrecao).divide(sigma, 8, RoundingMode.HALF_UP);
			BigDecimal novaArea = areaTeorica.max(AREA_MINIMA);
			BigDecimal maiorDimensao = arredondarParaCima(novaArea.divide(menorDimensao, 8, RoundingMode.CEILING))
				.max(menorDimensao);
			novaArea = menorDimensao.multiply(maiorDimensao);
			if (novaArea.compareTo(areaAdotada) == 0) break;
			areaAdotada = novaArea;
		}
		BigDecimal maiorDimensao = areaAdotada.divide(menorDimensao, 8, RoundingMode.HALF_UP);
		parcelas.add(new ParcelaSolicitacaoPilar("PESO_PROPRIO_PILAR", "Peso próprio do trecho do pilar",
			pesoProprio, GAMMA_CONCRETO_MOLDADO_LOCAL, pesoProprio.multiply(GAMMA_CONCRETO_MOLDADO_LOCAL), "kN"));

		var comparacaoCarga = calculadoraResistencia.calcular(solicitacaoTotal, areaAdotada,
				fck);
		return new ResultadoPilar("PILAR-GEO-001", entrada.alturaLivre(), entrada.posicao(), menorDimensao,
			maiorDimensao, areaTeorica, areaAdotada, gammaCorrecao, gammaN, solicitacaoViga,
			pesoProprio, solicitacaoTotal, List.copyOf(parcelas), comparacaoCarga, "NAO_VERIFICADO",
			"Cada ação característica incidente é majorada pelo coeficiente existente; nas vigas biapoiadas, R_k = q_k x L / 2. "
				+ "N_d = γ_n x [soma das ações de cálculo + 1,35 x peso próprio do pilar]; "
				+ "A_c = (N_d / σ_id) x γ_corr; seção arredondada para centímetros inteiros e área mínima de 360 cm².",
			"Melo (2013), p. 33-36 e apêndice A; ABNT NBR 8681:2003, versão corrigida 2004, 5.1.3 e tabelas 1 e 4; "
				+ "ABNT NBR 6118:2023, 13.2.3; ABNT NBR 6120:2019, Tabela 1",
			"Pré-dimensionamento de um pilar de um pavimento que recebe reações das vigas biapoiadas conectadas e, quando informadas, "
				+ "reações tributárias da laje já calculadas pelo modelo. "
				+ "A fórmula de Melo usa tensão ideal histórica para CA-50 e 2% de armadura. Não verifica esbeltez, excentricidades, "
				+ "efeitos de segunda ordem, flexo-compressão, armaduras, estabilidade ou detalhamento.");
	}

	private void validar(EntradaPilar entrada, BigDecimal fck) {
		if (entrada.alturaLivre() == null || entrada.alturaLivre().compareTo(BigDecimal.ZERO) <= 0)
			throw new AnaliseGeometricaInvalidaException("A altura livre do pilar deve ser maior que zero");
		if (!CORRECAO_POSICAO.containsKey(entrada.posicao()))
			throw new AnaliseGeometricaInvalidaException("A posição do pilar deve ser intermediário, extremidade ou canto");
		BigDecimal dimensao = entrada.menorDimensao() == null ? DIMENSAO_USUAL : entrada.menorDimensao();
		if (dimensao.compareTo(DIMENSAO_EXCEPCIONAL_MINIMA) < 0)
			throw new AnaliseGeometricaInvalidaException("A menor dimensão do pilar não pode ser inferior a 14 cm");
		if (fck == null || !SIGMA_ID.containsKey(fck.stripTrailingZeros().toPlainString()))
			throw new AnaliseGeometricaInvalidaException("PILAR-GEO-001 aceita classes de concreto C20 a C50, em intervalos de 5 MPa");
	}

	private BigDecimal calcularGammaN(BigDecimal dimensaoMetros) {
		if (dimensaoMetros.compareTo(DIMENSAO_USUAL) >= 0) return BigDecimal.ONE.setScale(2);
		BigDecimal centimetros = dimensaoMetros.multiply(new BigDecimal("100"));
		return new BigDecimal("1.95").subtract(new BigDecimal("0.05").multiply(centimetros));
	}

	private BigDecimal arredondarParaCima(BigDecimal valor) {
		return valor.divide(MODULO_CONSTRUTIVO, 0, RoundingMode.CEILING).multiply(MODULO_CONSTRUTIVO);
	}
}
