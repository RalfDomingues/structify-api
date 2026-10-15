package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.PainelParede;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.PilarDistribuido;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.RegraDistribuicaoPaineis;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.ComposicaoMadeiraTradicional;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.InventarioVedacaoMadeira;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.ResultadoVedacaoMadeiraPainel;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.pilar.CalculadoraPilarConcreto;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.pilar.ResultadoPilar;
import io.github.ralfdomingues.structify.dominio.regratecnica.CalculadoraAcaoLinearMadeira;
import io.github.ralfdomingues.structify.dominio.regratecnica.CalculadoraAcaoAlvenariaPorTrecho;
import io.github.ralfdomingues.structify.dominio.regratecnica.RegraCargaLinearAlvenaria;
import io.github.ralfdomingues.structify.dominio.viga.CalculadoraVigaBiapoiada;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import io.github.ralfdomingues.structify.dominio.viga.ResultadoViga;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class MontadorDistribuicaoEstrutural {
	private static final BigDecimal DIMENSAO_PADRAO_PILAR = new BigDecimal("0.19");
	private final CalculadoraVigaBiapoiada calculadoraViga = new CalculadoraVigaBiapoiada();
	private final CalculadoraPilarConcreto calculadoraPilar = new CalculadoraPilarConcreto();
	private final RegraDistribuicaoPaineis regraDistribuicaoPaineis = new RegraDistribuicaoPaineis();
	private final CalculadoraAcaoLinearMadeira calculadoraAcaoMadeira = new CalculadoraAcaoLinearMadeira();
	private final CalculadoraAcaoAlvenariaPorTrecho calculadoraAcaoAlvenaria = new CalculadoraAcaoAlvenariaPorTrecho();
	private final RegraCargaLinearAlvenaria regraCargaAlvenaria = new RegraCargaLinearAlvenaria();

	public ResultadoDistribuicaoEstrutural montar(
		Parede parede, List<Abertura> aberturas, Material material, EntradaViga entradaViga,
		EntradaPilar entradaPilar, BigDecimal acaoLinearParede
	) {
		return montar(parede, aberturas, material, entradaViga, entradaPilar, acaoLinearParede, List.of());
	}

	public ResultadoDistribuicaoEstrutural montar(
		Parede parede, List<Abertura> aberturas, Material material, EntradaViga entradaViga,
		EntradaPilar entradaPilar, BigDecimal acaoLinearParede, List<BigDecimal> apoiosIntermediarios
	) {
		BigDecimal comprimentoParede = parede.comprimento();
		boolean possuiEstruturaCompleta = entradaViga != null && entradaPilar != null;
		List<BigDecimal> apoios = apoiosIntermediarios == null ? List.of() : apoiosIntermediarios;
		if (!apoios.isEmpty() && !possuiEstruturaCompleta) {
			throw new AnaliseGeometricaInvalidaException("Apoios intermediários exigem viga e pilar configurados");
		}
		if (!apoios.isEmpty()) validarApoios(apoios, comprimentoParede, dimensaoPilarAdotada(entradaPilar), aberturas);
		int quantidadePaineis = !apoios.isEmpty() ? apoios.size() + 1 : possuiEstruturaCompleta
			? regraDistribuicaoPaineis.calcularQuantidadePaineis(comprimentoParede) : 1;
		BigDecimal comprimentoPainel = comprimentoParede.divide(BigDecimal.valueOf(quantidadePaineis), 8, RoundingMode.HALF_UP);
		List<BigDecimal> limites = new ArrayList<>();
		limites.add(BigDecimal.ZERO);
		if (!apoios.isEmpty()) limites.addAll(apoios);
		else for (int indice = 1; indice < quantidadePaineis; indice++)
			limites.add(comprimentoPainel.multiply(BigDecimal.valueOf(indice)));
		limites.add(comprimentoParede);
		List<PainelParede> paineis = new ArrayList<>();
		for (int indice = 0; indice < quantidadePaineis; indice++) {
			BigDecimal inicio = limites.get(indice);
			BigDecimal fim = limites.get(indice + 1);
			BigDecimal inicioVedacao = inicio;
			BigDecimal fimVedacao = fim;
			if (material == Material.TABUA_E_MATA_JUNTA && possuiEstruturaCompleta) {
				BigDecimal dimensaoPilar = dimensaoPilarAdotada(entradaPilar);
				BigDecimal metadePilar = dimensaoPilar.divide(BigDecimal.valueOf(2));
				inicioVedacao = inicio.add(indice == 0 ? dimensaoPilar : metadePilar);
				fimVedacao = fim.subtract(indice == quantidadePaineis - 1 ? dimensaoPilar : metadePilar);
				if (fimVedacao.compareTo(inicioVedacao) <= 0) {
					throw new AnaliseGeometricaInvalidaException(
						"A distribuição não deixa largura positiva para a vedação entre os pilares");
				}
			}
			ResultadoVedacaoMadeiraPainel resultadoMadeira = null;
			BigDecimal cargaParedePainel = acaoLinearParede;
			if (material != Material.TABUA_E_MATA_JUNTA && acaoLinearParede != null) {
				BigDecimal pesoPorArea = regraCargaAlvenaria.pesoPorAreaNominal(parede, material);
				cargaParedePainel = calculadoraAcaoAlvenaria.acaoMedia(
					parede, aberturas, pesoPorArea, inicio, fim);
			}
			if (material == Material.TABUA_E_MATA_JUNTA) {
				var inventario = InventarioVedacaoMadeira.calcularTrecho(parede, aberturas,
					ComposicaoMadeiraTradicional.parametros(parede), inicioVedacao, fimVedacao);
				var acao = calculadoraAcaoMadeira.calcularTrecho(parede, aberturas, inicioVedacao, fimVedacao);
				cargaParedePainel = acao.pesoTotal().divide(fim.subtract(inicio), 8, RoundingMode.HALF_UP);
				resultadoMadeira = new ResultadoVedacaoMadeiraPainel(inventario.areaTabuas(),
					inventario.metrosMataJuntas(), inventario.quantidadeTabuas(parede.altura(), new BigDecimal("0.30")),
					inventario.quantidadeMataJuntas(), inventario.volumeTabuas(), inventario.volumeMataJuntas(),
					inventario.volumeTotal(), acao.pesoTotal(), cargaParedePainel,
					"Área de tábuas e trechos de mata-junta recortados de " + inicioVedacao + " a " + fimVedacao
						+ " m; peso = volume instalado × 5,3955 kN/m³; q equivalente = peso / vão nominal da viga, "
						+ "para conservar a carga total transmitida.",
					"Szucs e Batista (2007); Batista (2007); IPT, ficha pinho-do-paraná.",
					"Limite axial teórico condicional separado; mata-junta proporcional à parede, com referência provisória de 1,2 cm para 10 cm. "
						+ "Pilares e vigas de concreto, se informados, têm cálculos separados.");
			}
			ResultadoViga viga = null;
			if (entradaViga != null && acaoLinearParede != null) {
				BigDecimal areaInfluencia = entradaViga.areaInfluenciaLaje() == null ? null
					: entradaViga.areaInfluenciaLaje().multiply(fim.subtract(inicio))
						.divide(comprimentoParede, 8, RoundingMode.HALF_UP);
				EntradaViga entradaPainel = new EntradaViga(entradaViga.largura(), entradaViga.fck(),
					entradaViga.cargaLajePorArea(), areaInfluencia, entradaViga.vaoLaje(), entradaViga.espessuraLaje(), entradaViga.tipoUsoLaje(),
					entradaViga.sobrecargaPersonalizadaLaje(), entradaViga.cargaAdicionalLinear(), entradaViga.naturezaCargaAdicional());
				viga = calculadoraViga.calcular(entradaPainel, cargaParedePainel, fim.subtract(inicio));
			}
			paineis.add(new PainelParede(indice + 1, inicio, fim, fim.subtract(inicio), viga, resultadoMadeira,
				inicioVedacao, fimVedacao, fimVedacao.subtract(inicioVedacao)));
		}

		List<PilarDistribuido> pilares = new ArrayList<>();
		boolean proporApoios = entradaPilar != null;
		for (int indice = 0; proporApoios && indice <= quantidadePaineis; indice++) {
			List<Integer> paineisConectados = new ArrayList<>();
			List<ResultadoViga> vigasConectadas = new ArrayList<>();
			if (indice > 0) {
				paineisConectados.add(indice);
				if (paineis.get(indice - 1).resultadoViga() != null) vigasConectadas.add(paineis.get(indice - 1).resultadoViga());
			}
			if (indice < quantidadePaineis) {
				paineisConectados.add(indice + 1);
				if (paineis.get(indice).resultadoViga() != null) vigasConectadas.add(paineis.get(indice).resultadoViga());
			}
			String classificacao = indice == 0 || indice == quantidadePaineis ? "EXTREMIDADE" : "INTERMEDIARIO";
			ResultadoPilar pilar = null;
			if (entradaPilar != null && !vigasConectadas.isEmpty()) {
				pilar = calculadoraPilar.calcular(new EntradaPilar(entradaPilar.alturaLivre(), classificacao,
					entradaPilar.menorDimensao()), vigasConectadas);
			}
			BigDecimal dimensaoPilar = dimensaoPilarAdotada(entradaPilar);
			BigDecimal metadePilar = dimensaoPilar.divide(BigDecimal.valueOf(2));
			BigDecimal posicaoNominal = limites.get(indice);
			BigDecimal inicioPilar = indice == 0 ? BigDecimal.ZERO
				: indice == quantidadePaineis ? comprimentoParede.subtract(dimensaoPilar) : posicaoNominal.subtract(metadePilar);
			BigDecimal fimPilar = indice == 0 ? dimensaoPilar
				: indice == quantidadePaineis ? comprimentoParede : posicaoNominal.add(metadePilar);
			BigDecimal centroPilar = inicioPilar.add(fimPilar).divide(BigDecimal.valueOf(2));
			pilares.add(new PilarDistribuido(indice + 1, centroPilar, inicioPilar, fimPilar, dimensaoPilar,
				classificacao, List.copyOf(paineisConectados), pilar));
		}

		String memoriaDistribuicao = !apoios.isEmpty()
			? "Apoios intermediários explícitos nas posições " + apoios + " m definem os limites dos painéis."
				+ " A existência física desses pilares e suas ligações deve ser confirmada no modelo global."
			: possuiEstruturaCompleta
			? "Com viga e pilares configurados, a quantidade de painéis aproxima cada trecho de 4,5 m e mantém os comprimentos entre 3 m e 7 m."
				+ " Os pilares foram distribuídos dentro do comprimento total da parede, nas extremidades e divisões dos painéis."
				+ " A menor dimensão informada foi adotada no sentido longitudinal da parede."
			: entradaViga != null
				? "Sem pilares configurados, a parede foi mantida como um único trecho preliminar no comprimento total."
					+ " Não foram criadas juntas estruturais nem apoios intermediários."
				: "Sem viga e pilares configurados, a parede foi mantida contínua, sem juntas estruturais internas."
					+ " Eventuais juntas construtivas pertencem a uma regra específica ainda não aplicada.";
		return new ResultadoDistribuicaoEstrutural("PAINEL-GEO-001", quantidadePaineis, pilares.size(),
			RegraDistribuicaoPaineis.COMPRIMENTO_ALVO, RegraDistribuicaoPaineis.COMPRIMENTO_MINIMO_REFERENCIA,
			RegraDistribuicaoPaineis.COMPRIMENTO_MAXIMO_REFERENCIA, List.copyOf(paineis), List.copyOf(pilares),
			"NAO_VERIFICADO", memoriaDistribuicao,
			"Melo (2013), diretrizes de concepção estrutural; Pinheiro, Muzardo e Santos, seção 4.4.",
			"Distribuição geométrica preliminar. Não verifica resistência, estabilidade, vento, ligações, juntas ou fundações.");
	}

	private void validarApoios(List<BigDecimal> apoios, BigDecimal comprimento, BigDecimal dimensaoPilar,
		List<Abertura> aberturas) {
		BigDecimal anterior = BigDecimal.ZERO;
		BigDecimal limiteExtremo = dimensaoPilar.multiply(new BigDecimal("1.5"));
		for (BigDecimal apoio : apoios) {
			if (apoio == null || apoio.subtract(anterior).compareTo(dimensaoPilar) <= 0
				|| apoio.compareTo(limiteExtremo) <= 0
				|| comprimento.subtract(apoio).compareTo(limiteExtremo) <= 0) {
				throw new AnaliseGeometricaInvalidaException("Apoios intermediários devem estar ordenados, dentro da parede e sem sobreposição");
			}
			BigDecimal metade = dimensaoPilar.divide(BigDecimal.valueOf(2));
			for (Abertura abertura : aberturas) {
				if (abertura.possuiPosicaoInformada()
					&& apoio.subtract(metade).compareTo(abertura.fimHorizontal()) < 0
					&& apoio.add(metade).compareTo(abertura.inicioHorizontal()) > 0) {
					throw new AnaliseGeometricaInvalidaException("Um apoio intermediário coincide com uma abertura");
				}
			}
			anterior = apoio;
		}
	}


	private BigDecimal dimensaoPilarAdotada(EntradaPilar entradaPilar) {
		return entradaPilar.menorDimensao() == null ? DIMENSAO_PADRAO_PILAR : entradaPilar.menorDimensao();
	}
}

