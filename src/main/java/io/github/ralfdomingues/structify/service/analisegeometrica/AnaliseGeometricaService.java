package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.estimativa.CalculadoraEstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.ConsolidadorMateriais;
import io.github.ralfdomingues.structify.dominio.estimativa.ComposicaoMadeiraTradicional;
import io.github.ralfdomingues.structify.dominio.estimativa.InventarioVedacaoMadeira;
import io.github.ralfdomingues.structify.dominio.estimativa.GeometriaMadeira;
import io.github.ralfdomingues.structify.dominio.estimativa.ResultadoVedacaoMadeiraPainel;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.material.MaterialNaoEncontradoException;
import io.github.ralfdomingues.structify.dominio.regratecnica.RegraCargaLinearParede;
import io.github.ralfdomingues.structify.dominio.regratecnica.CalculadoraAcaoLinearMadeira;
import java.math.BigDecimal;
import java.util.List;
import io.github.ralfdomingues.structify.dominio.viga.CalculadoraVigaBiapoiada;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import io.github.ralfdomingues.structify.dominio.viga.ResultadoViga;
import io.github.ralfdomingues.structify.dominio.pilar.CalculadoraPilarConcreto;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.pilar.ResultadoPilar;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.PainelParede;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.PilarDistribuido;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.RegraDistribuicaoPaineis;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import java.math.RoundingMode;
import java.util.ArrayList;
import io.github.ralfdomingues.structify.dominio.avaliacao.AvaliadorConfiguracao;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.CalculadoraElementosVao;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.CalculadoraSolicitacoesVao;
import org.springframework.stereotype.Service;

@Service
public class AnaliseGeometricaService {
	private static final BigDecimal DIMENSAO_PADRAO_PILAR = new BigDecimal("0.19");

	private final CalculadoraEstimativaMaterial calculadoraEstimativaMaterial = new CalculadoraEstimativaMaterial();
	private final RegraCargaLinearParede regraCargaLinearParede = new RegraCargaLinearParede();
	private final CalculadoraVigaBiapoiada calculadoraViga = new CalculadoraVigaBiapoiada();
	private final CalculadoraPilarConcreto calculadoraPilar = new CalculadoraPilarConcreto();
	private final RegraDistribuicaoPaineis regraDistribuicaoPaineis = new RegraDistribuicaoPaineis();
	private final AvaliadorConfiguracao avaliadorConfiguracao = new AvaliadorConfiguracao();
	private final CalculadoraElementosVao calculadoraElementosVao = new CalculadoraElementosVao();
	private final CalculadoraSolicitacoesVao calculadoraSolicitacoesVao = new CalculadoraSolicitacoesVao();
	private final ConsolidadorMateriais consolidadorMateriais = new ConsolidadorMateriais();
	private final CalculadoraAcaoLinearMadeira calculadoraAcaoMadeira = new CalculadoraAcaoLinearMadeira();

	public ResultadoAnaliseGeometrica analisar(
		BigDecimal comprimento,
		BigDecimal altura,
		BigDecimal espessura,
		String codigoMaterial
	) {
		return analisar(comprimento, altura, espessura, codigoMaterial, List.of());
	}

	public ResultadoAnaliseGeometrica analisar(
		BigDecimal comprimento,
		BigDecimal altura,
		BigDecimal espessura,
		String codigoMaterial,
		List<Abertura> aberturas
	) {
		return analisar(comprimento, altura, espessura, codigoMaterial, aberturas, null, null);
	}

	public ResultadoAnaliseGeometrica analisar(
		BigDecimal comprimento, BigDecimal altura, BigDecimal espessura, String codigoMaterial,
		List<Abertura> aberturas, EntradaViga entradaViga
	) {
		return analisar(comprimento, altura, espessura, codigoMaterial, aberturas, entradaViga, null);
	}

	public ResultadoAnaliseGeometrica analisar(
		BigDecimal comprimento, BigDecimal altura, BigDecimal espessura, String codigoMaterial,
		List<Abertura> aberturas, EntradaViga entradaViga, EntradaPilar entradaPilar
	) {
		Parede parede = new Parede(comprimento, altura, espessura);
		Material material = Material.buscarPorCodigo(codigoMaterial)
			.orElseThrow(() -> new MaterialNaoEncontradoException(codigoMaterial));
		BigDecimal dimensaoPilar = entradaPilar == null ? null : dimensaoPilarAdotada(entradaPilar);
		if (dimensaoPilar != null && dimensaoPilar.multiply(BigDecimal.valueOf(2)).compareTo(comprimento) > 0) {
			throw new AnaliseGeometricaInvalidaException(
				"A parede deve comportar integralmente os dois pilares extremos dentro do comprimento informado");
		}
		if (entradaPilar != null && entradaViga == null) {
			throw new AnaliseGeometricaInvalidaException(
				"O pilar exige uma viga calculada para fornecer sua reação de apoio");
		}
		parede.validarEncaixeAberturas(aberturas,
			material.sistemaConstrutivo() == io.github.ralfdomingues.structify.dominio.material.SistemaConstrutivo.ALVENARIA);
		if (material == Material.TABUA_E_MATA_JUNTA) GeometriaMadeira.validarVaosResolvidos(parede, aberturas);
		validarReservaDaLaje(altura, entradaViga, aberturas,
			material.sistemaConstrutivo() == io.github.ralfdomingues.structify.dominio.material.SistemaConstrutivo.ALVENARIA);
		BigDecimal areaBruta = parede.calcularArea();
		BigDecimal areaPortas = parede.calcularAreaPortas(aberturas);
		BigDecimal areaJanelas = parede.calcularAreaJanelas(aberturas);
		BigDecimal areaAberturas = parede.calcularAreaAberturas(aberturas);
		BigDecimal areaLiquida = parede.calcularAreaLiquida(aberturas);

		if (areaLiquida.compareTo(BigDecimal.ZERO) < 0) {
			throw new AnaliseGeometricaInvalidaException("A área total de aberturas não pode ser maior que a área da parede");
		}

		BigDecimal volumeLiquido = parede.calcularVolumeLiquido(aberturas);
		var elementosVao = material.sistemaConstrutivo() == io.github.ralfdomingues.structify.dominio.material.SistemaConstrutivo.ALVENARIA
			? calculadoraElementosVao.calcular(parede, aberturas) : List.<io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao>of();
		BigDecimal areaElementosLocais = elementosVao.stream()
			.filter(elemento -> elemento.aplicavel() && elemento.cabeNaParede())
			.map(elemento -> elemento.comprimento().multiply(elemento.altura()))
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		EstimativaMaterial estimativaMaterial = material.sistemaConstrutivo() == io.github.ralfdomingues.structify.dominio.material.SistemaConstrutivo.TABUA_E_MATA_JUNTA
			? calculadoraEstimativaMaterial.estimarMadeira(parede, aberturas, material)
			: calculadoraEstimativaMaterial.estimarAlvenaria(areaLiquida, areaElementosLocais, espessura, !aberturas.isEmpty(), material);

		List<io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica> resultadosRegras =
			List.of(regraCargaLinearParede.avaliar(parede, material, aberturas));
		elementosVao = calculadoraSolicitacoesVao.calcular(parede, aberturas, elementosVao,
			resultadosRegras.getFirst(), entradaViga == null ? null : entradaViga.espessuraLaje());
		ResultadoDistribuicaoEstrutural distribuicaoEstrutural = criarDistribuicaoEstrutural(
			parede, aberturas, material, entradaViga, entradaPilar, resultadosRegras.getFirst().valor());
		if (material == Material.TABUA_E_MATA_JUNTA && entradaPilar != null) {
			var inventarioSemPilares = somarInventariosDosPaineis(distribuicaoEstrutural);
			estimativaMaterial = calculadoraEstimativaMaterial.estimarMadeira(parede, material,
				inventarioSemPilares,
				"A vedação foi recortada nas faces dos pilares de concreto explicitamente configurados; "
					+ "as faixas ocupadas pelos pilares não foram contadas como tábuas ou mata-juntas.");
		}
		boolean possuiVigaCalculada = distribuicaoEstrutural.paineis().stream()
			.map(PainelParede::resultadoViga).anyMatch(java.util.Objects::nonNull);
		if (entradaPilar != null && !possuiVigaCalculada) {
			throw new AnaliseGeometricaInvalidaException("O pilar exige uma viga calculada para fornecer sua reação de apoio");
		}
		var consolidacaoMateriais = consolidadorMateriais.consolidar(estimativaMaterial, elementosVao,
			distribuicaoEstrutural, entradaViga);
		var avaliacaoConfiguracao = avaliadorConfiguracao.avaliar(estimativaMaterial, resultadosRegras,
			distribuicaoEstrutural, aberturas, elementosVao, entradaViga != null, entradaPilar != null);

		return new ResultadoAnaliseGeometrica(
			areaBruta,
			volumeLiquido,
			areaBruta,
			areaPortas,
			areaJanelas,
			areaAberturas,
			areaLiquida,
			"área total de aberturas = largura x altura x quantidade; área líquida = área bruta - área total de aberturas",
			estimativaMaterial,
			resultadosRegras,
			distribuicaoEstrutural,
			avaliacaoConfiguracao,
			elementosVao,
			consolidacaoMateriais
		);
	}

	private void validarReservaDaLaje(BigDecimal alturaParede, EntradaViga entradaViga,
		List<Abertura> aberturas, boolean alvenaria) {
		if (entradaViga == null || entradaViga.espessuraLaje() == null) return;
		if (entradaViga.espessuraLaje().compareTo(alturaParede) > 0) {
			throw new AnaliseGeometricaInvalidaException(
				"A espessura da laje deve caber dentro da altura total da parede");
		}
		BigDecimal inicioLaje = alturaParede.subtract(entradaViga.espessuraLaje());
		for (Abertura abertura : aberturas) {
			if (!abertura.possuiPosicaoInformada()) continue;
			BigDecimal alturaVerga = alvenaria && abertura.largura().compareTo(new BigDecimal("1.50")) <= 0
				? new BigDecimal("0.10") : BigDecimal.ZERO;
			if (abertura.topo().add(alturaVerga).compareTo(inicioLaje) > 0) {
				throw new AnaliseGeometricaInvalidaException(
					"A abertura e sua zona técnica não podem atravessar a faixa ocupada pela laje");
			}
		}
	}

	private ResultadoDistribuicaoEstrutural criarDistribuicaoEstrutural(
		Parede parede, List<Abertura> aberturas, Material material, EntradaViga entradaViga,
		EntradaPilar entradaPilar, BigDecimal acaoLinearParede
	) {
		BigDecimal comprimentoParede = parede.comprimento();
		boolean possuiEstruturaCompleta = entradaViga != null && entradaPilar != null;
		int quantidadePaineis = possuiEstruturaCompleta
			? regraDistribuicaoPaineis.calcularQuantidadePaineis(comprimentoParede) : 1;
		BigDecimal comprimentoPainel = comprimentoParede.divide(BigDecimal.valueOf(quantidadePaineis), 8, RoundingMode.HALF_UP);
		List<PainelParede> paineis = new ArrayList<>();
		for (int indice = 0; indice < quantidadePaineis; indice++) {
			BigDecimal inicio = comprimentoPainel.multiply(BigDecimal.valueOf(indice));
			BigDecimal fim = indice == quantidadePaineis - 1 ? comprimentoParede : comprimentoPainel.multiply(BigDecimal.valueOf(indice + 1));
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
			if (material == Material.TABUA_E_MATA_JUNTA) {
				var inventario = InventarioVedacaoMadeira.calcularTrecho(parede, aberturas,
					ComposicaoMadeiraTradicional.parametros(), inicioVedacao, fimVedacao);
				var acao = calculadoraAcaoMadeira.calcularTrecho(parede, aberturas, inicioVedacao, fimVedacao);
				cargaParedePainel = acao.pesoTotal().divide(fim.subtract(inicio), 8, RoundingMode.HALF_UP);
				resultadoMadeira = new ResultadoVedacaoMadeiraPainel(inventario.areaTabuas(),
					inventario.metrosMataJuntas(), inventario.volumeTabuas(), inventario.volumeMataJuntas(),
					inventario.volumeTotal(), acao.pesoTotal(), cargaParedePainel,
					"Área de tábuas e trechos de mata-junta recortados de " + inicioVedacao + " a " + fimVedacao
						+ " m; peso = volume instalado × 5,3955 kN/m³; q equivalente = peso / vão nominal da viga, "
						+ "para conservar a carga total transmitida.",
					"Szucs e Batista (2007); Batista (2007); IPT, ficha pinho-do-paraná.",
					"Estimativa da vedação sem verificação resistente. Mata-junta 6 × 1,2 cm provisória. "
						+ "Pilares e vigas de concreto, se informados, têm cálculos separados.");
			}
			ResultadoViga viga = null;
			if (entradaViga != null && acaoLinearParede != null) {
				BigDecimal areaInfluencia = entradaViga.areaInfluenciaLaje() == null ? null
					: entradaViga.areaInfluenciaLaje().divide(BigDecimal.valueOf(quantidadePaineis), 8, RoundingMode.HALF_UP);
				EntradaViga entradaPainel = new EntradaViga(entradaViga.largura(), entradaViga.fck(),
					entradaViga.cargaLajePorArea(), areaInfluencia, entradaViga.espessuraLaje(), entradaViga.tipoUsoLaje(),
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
			BigDecimal posicaoNominal = indice == quantidadePaineis
				? comprimentoParede : comprimentoPainel.multiply(BigDecimal.valueOf(indice));
			BigDecimal inicioPilar = indice == 0 ? BigDecimal.ZERO
				: indice == quantidadePaineis ? comprimentoParede.subtract(dimensaoPilar) : posicaoNominal.subtract(metadePilar);
			BigDecimal fimPilar = indice == 0 ? dimensaoPilar
				: indice == quantidadePaineis ? comprimentoParede : posicaoNominal.add(metadePilar);
			BigDecimal centroPilar = inicioPilar.add(fimPilar).divide(BigDecimal.valueOf(2));
			pilares.add(new PilarDistribuido(indice + 1, centroPilar, inicioPilar, fimPilar, dimensaoPilar,
				classificacao, List.copyOf(paineisConectados), pilar));
		}

		String memoriaDistribuicao = possuiEstruturaCompleta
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

	private InventarioVedacaoMadeira.Resultado somarInventariosDosPaineis(
		ResultadoDistribuicaoEstrutural distribuicao) {
		BigDecimal area = BigDecimal.ZERO;
		BigDecimal metros = BigDecimal.ZERO;
		BigDecimal volumeTabuas = BigDecimal.ZERO;
		BigDecimal volumeMataJuntas = BigDecimal.ZERO;
		for (PainelParede painel : distribuicao.paineis()) {
			ResultadoVedacaoMadeiraPainel resultado = painel.resultadoVedacaoMadeira();
			if (resultado == null) continue;
			area = area.add(resultado.areaTabuas());
			metros = metros.add(resultado.metrosMataJuntas());
			volumeTabuas = volumeTabuas.add(resultado.volumeTabuas());
			volumeMataJuntas = volumeMataJuntas.add(resultado.volumeMataJuntas());
		}
		return new InventarioVedacaoMadeira.Resultado(area, metros, volumeTabuas, volumeMataJuntas,
			volumeTabuas.add(volumeMataJuntas), List.of());
	}

	private BigDecimal dimensaoPilarAdotada(EntradaPilar entradaPilar) {
		return entradaPilar.menorDimensao() == null ? DIMENSAO_PADRAO_PILAR : entradaPilar.menorDimensao();
	}
}
