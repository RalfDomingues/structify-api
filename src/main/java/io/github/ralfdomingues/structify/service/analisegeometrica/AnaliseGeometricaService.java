package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.estimativa.CalculadoraEstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.material.MaterialNaoEncontradoException;
import io.github.ralfdomingues.structify.dominio.regratecnica.RegraCargaLinearParede;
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
import org.springframework.stereotype.Service;

@Service
public class AnaliseGeometricaService {

	private final CalculadoraEstimativaMaterial calculadoraEstimativaMaterial = new CalculadoraEstimativaMaterial();
	private final RegraCargaLinearParede regraCargaLinearParede = new RegraCargaLinearParede();
	private final CalculadoraVigaBiapoiada calculadoraViga = new CalculadoraVigaBiapoiada();
	private final CalculadoraPilarConcreto calculadoraPilar = new CalculadoraPilarConcreto();
	private final RegraDistribuicaoPaineis regraDistribuicaoPaineis = new RegraDistribuicaoPaineis();
	private final AvaliadorConfiguracao avaliadorConfiguracao = new AvaliadorConfiguracao();
	private final CalculadoraElementosVao calculadoraElementosVao = new CalculadoraElementosVao();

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
		parede.validarEncaixeAberturas(aberturas);
		Material material = Material.buscarPorCodigo(codigoMaterial)
			.orElseThrow(() -> new MaterialNaoEncontradoException(codigoMaterial));
		BigDecimal areaBruta = parede.calcularArea();
		BigDecimal areaPortas = parede.calcularAreaPortas(aberturas);
		BigDecimal areaJanelas = parede.calcularAreaJanelas(aberturas);
		BigDecimal areaAberturas = parede.calcularAreaAberturas(aberturas);
		BigDecimal areaLiquida = parede.calcularAreaLiquida(aberturas);

		if (areaLiquida.compareTo(BigDecimal.ZERO) < 0) {
			throw new AnaliseGeometricaInvalidaException("A área total de aberturas não pode ser maior que a área da parede");
		}

		BigDecimal volumeLiquido = parede.calcularVolumeLiquido(aberturas);
		EstimativaMaterial estimativaMaterial = material.sistemaConstrutivo() == io.github.ralfdomingues.structify.dominio.material.SistemaConstrutivo.TABUA_E_MATA_JUNTA
			? calculadoraEstimativaMaterial.estimarMadeira(parede, aberturas, material)
			: calculadoraEstimativaMaterial.estimarAlvenaria(areaLiquida, espessura, !aberturas.isEmpty(), material);

		List<io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica> resultadosRegras =
			List.of(regraCargaLinearParede.avaliar(parede, material, aberturas));
		ResultadoDistribuicaoEstrutural distribuicaoEstrutural = criarDistribuicaoEstrutural(
			comprimento, entradaViga, entradaPilar, resultadosRegras.getFirst().valor());
		ResultadoViga resultadoViga = distribuicaoEstrutural.paineis().stream()
			.map(PainelParede::resultadoViga).filter(java.util.Objects::nonNull).findFirst().orElse(null);
		if (entradaPilar != null && resultadoViga == null) {
			throw new AnaliseGeometricaInvalidaException("O pilar exige uma viga calculada para fornecer sua reação de apoio");
		}
		ResultadoPilar resultadoPilar = distribuicaoEstrutural.pilares().stream()
			.map(PilarDistribuido::resultadoPilar).filter(java.util.Objects::nonNull).findFirst().orElse(null);
		var elementosVao = material.sistemaConstrutivo() == io.github.ralfdomingues.structify.dominio.material.SistemaConstrutivo.ALVENARIA
			? calculadoraElementosVao.calcular(parede, aberturas) : List.<io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao>of();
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
			resultadoViga,
			resultadoPilar,
			distribuicaoEstrutural,
			avaliacaoConfiguracao,
			elementosVao
		);
	}

	private ResultadoDistribuicaoEstrutural criarDistribuicaoEstrutural(
		BigDecimal comprimentoParede, EntradaViga entradaViga, EntradaPilar entradaPilar, BigDecimal acaoLinearParede
	) {
		int quantidadePaineis = regraDistribuicaoPaineis.calcularQuantidadePaineis(comprimentoParede);
		BigDecimal comprimentoPainel = comprimentoParede.divide(BigDecimal.valueOf(quantidadePaineis), 8, RoundingMode.HALF_UP);
		List<PainelParede> paineis = new ArrayList<>();
		for (int indice = 0; indice < quantidadePaineis; indice++) {
			BigDecimal inicio = comprimentoPainel.multiply(BigDecimal.valueOf(indice));
			BigDecimal fim = indice == quantidadePaineis - 1 ? comprimentoParede : comprimentoPainel.multiply(BigDecimal.valueOf(indice + 1));
			ResultadoViga viga = null;
			if (entradaViga != null && acaoLinearParede != null) {
				BigDecimal areaInfluencia = entradaViga.areaInfluenciaLaje() == null ? null
					: entradaViga.areaInfluenciaLaje().divide(BigDecimal.valueOf(quantidadePaineis), 8, RoundingMode.HALF_UP);
				EntradaViga entradaPainel = new EntradaViga(entradaViga.largura(), entradaViga.fck(),
					entradaViga.cargaLajePorArea(), areaInfluencia, entradaViga.espessuraLaje(), entradaViga.tipoUsoLaje(),
					entradaViga.sobrecargaPersonalizadaLaje(), entradaViga.cargaAdicionalLinear(), entradaViga.naturezaCargaAdicional());
				viga = calculadoraViga.calcular(entradaPainel, acaoLinearParede, fim.subtract(inicio));
			}
			paineis.add(new PainelParede(indice + 1, inicio, fim, fim.subtract(inicio), viga));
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
				String posicaoCalculo = quantidadePaineis == 1 ? entradaPilar.posicao() : classificacao;
				pilar = calculadoraPilar.calcular(new EntradaPilar(entradaPilar.alturaLivre(), posicaoCalculo,
					entradaPilar.menorDimensao()), vigasConectadas);
			}
			BigDecimal posicaoPilar = indice == quantidadePaineis
				? comprimentoParede : comprimentoPainel.multiply(BigDecimal.valueOf(indice));
			pilares.add(new PilarDistribuido(indice + 1, posicaoPilar,
				classificacao, List.copyOf(paineisConectados), pilar));
		}

		String memoriaDistribuicao = "Para paredes acima de 7 m, a quantidade de painéis aproxima cada trecho de 4,5 m "
			+ "e mantém os comprimentos entre 3 m e 7 m."
			+ (entradaPilar == null ? " Pilares não foram gerados porque o elemento não foi configurado."
				: " Pilares foram distribuídos nas extremidades e divisões dos painéis.");
		return new ResultadoDistribuicaoEstrutural("PAINEL-GEO-001", quantidadePaineis, pilares.size(),
			RegraDistribuicaoPaineis.COMPRIMENTO_ALVO, RegraDistribuicaoPaineis.COMPRIMENTO_MINIMO_REFERENCIA,
			RegraDistribuicaoPaineis.COMPRIMENTO_MAXIMO_REFERENCIA, List.copyOf(paineis), List.copyOf(pilares),
			"NAO_VERIFICADO", memoriaDistribuicao,
			"Melo (2013), diretrizes de concepção estrutural; Pinheiro, Muzardo e Santos, seção 4.4.",
			"Distribuição geométrica preliminar. Não verifica resistência, estabilidade, vento, ligações, juntas ou fundações.");
	}
}
