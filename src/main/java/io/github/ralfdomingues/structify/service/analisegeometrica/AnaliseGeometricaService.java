package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ValidadorReservaVerticalLaje;
import io.github.ralfdomingues.structify.dominio.avaliacao.AvaliacaoConfiguracao;
import io.github.ralfdomingues.structify.dominio.avaliacao.AvaliadorConfiguracao;
import io.github.ralfdomingues.structify.dominio.avaliacao.AvaliadorCasaAraucaria;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.CalculadoraEstimativaMadeira;
import io.github.ralfdomingues.structify.dominio.estimativa.consolidacao.ConsolidadorMateriais;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.GeometriaMadeira;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.PainelParede;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import io.github.ralfdomingues.structify.dominio.madeira.AnaliseCasaAraucaria;
import io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.material.MaterialNaoEncontradoException;
import io.github.ralfdomingues.structify.dominio.material.SistemaConstrutivo;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.regratecnica.RegraCargaLinearParede;
import io.github.ralfdomingues.structify.dominio.regratecnica.RegraAcaoLinearVedacaoCasaAraucaria;
import io.github.ralfdomingues.structify.dominio.regratecnica.RegraResistenciaParede;
import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.CalculadoraSolicitacoesVao;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class AnaliseGeometricaService {
	private static final BigDecimal DIMENSAO_PADRAO_PILAR = new BigDecimal("0.19");

	private final CalculadoraEstimativaMadeira calculadoraEstimativaMadeira = new CalculadoraEstimativaMadeira();
	private final AnalisadorAlvenaria analisadorAlvenaria = new AnalisadorAlvenaria();
	private final AnalisadorCasaAraucaria analisadorCasaAraucaria = new AnalisadorCasaAraucaria();
	private final ReconciliadorMateriaisMadeira reconciliadorMateriaisMadeira = new ReconciliadorMateriaisMadeira();
	private final RegraAcaoLinearVedacaoCasaAraucaria regraAcaoLinearMadeira = new RegraAcaoLinearVedacaoCasaAraucaria();
	private final AvaliadorCasaAraucaria avaliadorCasaAraucaria = new AvaliadorCasaAraucaria();
	private final RegraCargaLinearParede regraCargaLinearParede = new RegraCargaLinearParede();
	private final RegraResistenciaParede regraResistenciaParede = new RegraResistenciaParede();
	private final AvaliadorConfiguracao avaliadorConfiguracao = new AvaliadorConfiguracao();
	private final CalculadoraSolicitacoesVao calculadoraSolicitacoesVao = new CalculadoraSolicitacoesVao();
	private final ValidadorReservaVerticalLaje validadorReservaVerticalLaje = new ValidadorReservaVerticalLaje();
	private final MontadorDistribuicaoEstrutural montadorDistribuicaoEstrutural = new MontadorDistribuicaoEstrutural();
	private final ConsolidadorMateriais consolidadorMateriais = new ConsolidadorMateriais();






	/** Executa uma análise completa sem depender dos modelos da camada HTTP. */
	public ResultadoCasoUsoAnaliseGeometrica executar(ComandoAnaliseGeometrica comando) {
		Objects.requireNonNull(comando, "comando");
		ResultadoAnaliseGeometrica resultado = analisar(comando.comprimento(), comando.altura(),
			comando.espessura(), comando.codigoMaterial(), comando.aberturas(), comando.viga(), comando.pilar(),
			comando.posicoesApoiosIntermediarios());
		if (comando.casaAraucaria() == null) {
			return new ResultadoCasoUsoAnaliseGeometrica(resultado, null);
		}

		ResultadoCasaAraucaria casa = calcularCasaAraucaria(comando.comprimento(), comando.altura(),
			comando.espessura(), comando.codigoMaterial(), comando.aberturas(),
			comando.casaAraucaria().larguraPilar(), true, comando.casaAraucaria().piso(),
			comando.casaAraucaria().cargaPisoCompartilhadoPermanente(),
			comando.casaAraucaria().cargaPisoCompartilhadoVariavel());
		resultado = reconciliarCasaAraucaria(resultado, comando.comprimento(), comando.altura(),
			comando.espessura(), casa);
		return new ResultadoCasoUsoAnaliseGeometrica(resultado, casa);
	}

	public ResultadoCasaAraucaria calcularCasaAraucaria(
		BigDecimal comprimento, BigDecimal altura, BigDecimal espessura, String codigoMaterial,
		List<Abertura> aberturas, BigDecimal larguraPilar, boolean incluirEsteiosIntermediarios,
		AnaliseCasaAraucaria.EntradaPiso piso) {
		return calcularCasaAraucaria(comprimento, altura, espessura, codigoMaterial, aberturas,
			larguraPilar, incluirEsteiosIntermediarios, piso, null, null);
	}

	public ResultadoCasaAraucaria calcularCasaAraucaria(
		BigDecimal comprimento, BigDecimal altura, BigDecimal espessura, String codigoMaterial,
		List<Abertura> aberturas, BigDecimal larguraPilar, boolean incluirEsteiosIntermediarios,
		AnaliseCasaAraucaria.EntradaPiso piso, BigDecimal cargaPermanente, BigDecimal cargaVariavel) {
		return analisadorCasaAraucaria.analisar(comprimento, altura, espessura, codigoMaterial,
			aberturas, larguraPilar, incluirEsteiosIntermediarios, piso, cargaPermanente, cargaVariavel);
	}

	public ResultadoAnaliseGeometrica reconciliarCasaAraucaria(ResultadoAnaliseGeometrica base,
		BigDecimal comprimento, BigDecimal altura, BigDecimal espessura, ResultadoCasaAraucaria casa) {
		Parede parede = new Parede(comprimento, altura, espessura);
		ResultadoMateriaisCasaAraucaria materiais = reconciliadorMateriaisMadeira.reconciliar(
			parede, base.distribuicaoEstrutural(), casa);
		var regra = regraAcaoLinearMadeira.avaliar(parede, base.resultadosRegrasTecnicas().getFirst(), casa);
		var avaliacao = avaliadorCasaAraucaria.avaliar(comprimento, materiais.estimativa(), casa);
		var resistencia = regraResistenciaParede.avaliar(parede, Material.TABUA_E_MATA_JUNTA, regra.valor());
		return new ResultadoAnaliseGeometrica(base.area(), base.volume(), base.areaBruta(),
			base.areaPortas(), base.areaJanelas(), base.areaAberturas(), base.areaLiquida(),
			base.memoriaCalculoAberturas(), materiais.estimativa(), List.of(regra, resistencia),
			base.distribuicaoEstrutural(), avaliacao, base.elementosVao(), materiais.consolidacao());
	}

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
		return analisar(comprimento, altura, espessura, codigoMaterial, aberturas, entradaViga,
			entradaPilar, List.of());
	}

	public ResultadoAnaliseGeometrica analisar(
		BigDecimal comprimento, BigDecimal altura, BigDecimal espessura, String codigoMaterial,
		List<Abertura> aberturas, EntradaViga entradaViga, EntradaPilar entradaPilar,
		List<BigDecimal> posicoesApoiosIntermediarios
	) {
		Parede parede = new Parede(comprimento, altura, espessura);
		Material material = Material.buscarPorCodigo(codigoMaterial)
			.orElseThrow(() -> new MaterialNaoEncontradoException(codigoMaterial));
		if (material == Material.TABUA_E_MATA_JUNTA && (entradaViga != null || entradaPilar != null)) {
			throw new AnaliseGeometricaInvalidaException(
				"A Casa de Araucária não pode ser combinada com estrutura de concreto");
		}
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
			material.sistemaConstrutivo() == SistemaConstrutivo.ALVENARIA);
		if (material == Material.TABUA_E_MATA_JUNTA) GeometriaMadeira.validarVaosResolvidos(parede, aberturas);
		validadorReservaVerticalLaje.validar(altura, entradaViga == null ? null : entradaViga.espessuraLaje(), aberturas,
			material.sistemaConstrutivo() == SistemaConstrutivo.ALVENARIA);
		BigDecimal areaBruta = parede.calcularArea();
		BigDecimal areaPortas = parede.calcularAreaPortas(aberturas);
		BigDecimal areaJanelas = parede.calcularAreaJanelas(aberturas);
		BigDecimal areaAberturas = parede.calcularAreaAberturas(aberturas);
		BigDecimal areaLiquida = parede.calcularAreaLiquida(aberturas);

		if (areaLiquida.compareTo(BigDecimal.ZERO) < 0) {
			throw new AnaliseGeometricaInvalidaException("A área total de aberturas não pode ser maior que a área da parede");
		}

		BigDecimal volumeLiquido = parede.calcularVolumeLiquido(aberturas);
		List<ElementoVao> elementosVao = List.of();
		EstimativaMaterial estimativaMaterial;
		if (material.sistemaConstrutivo() == SistemaConstrutivo.ALVENARIA) {
			var resultadoAlvenaria = analisadorAlvenaria.analisar(parede, aberturas, material, areaLiquida, espessura);
			elementosVao = resultadoAlvenaria.elementos();
			estimativaMaterial = resultadoAlvenaria.estimativa();
		} else {
			estimativaMaterial = calculadoraEstimativaMadeira.estimar(parede, aberturas, material);
		}

		ResultadoRegraTecnica cargaParede = regraCargaLinearParede.avaliar(parede, material, aberturas);
		List<ResultadoRegraTecnica> resultadosRegras = List.of(cargaParede,
			regraResistenciaParede.avaliar(parede, material, cargaParede.valor()));
		elementosVao = calculadoraSolicitacoesVao.calcular(parede, aberturas, elementosVao,
			resultadosRegras.getFirst(), regraCargaLinearParede.pesoPorAreaNominal(parede, material),
			entradaViga == null ? null : entradaViga.espessuraLaje());
		ResultadoDistribuicaoEstrutural distribuicaoEstrutural = montadorDistribuicaoEstrutural.montar(
			parede, aberturas, material, entradaViga, entradaPilar, resultadosRegras.getFirst().valor(),
			posicoesApoiosIntermediarios);
		boolean possuiVigaCalculada = distribuicaoEstrutural.paineis().stream()
			.map(PainelParede::resultadoViga).anyMatch(Objects::nonNull);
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

	private BigDecimal dimensaoPilarAdotada(EntradaPilar entradaPilar) {
		return entradaPilar.menorDimensao() == null ? DIMENSAO_PADRAO_PILAR : entradaPilar.menorDimensao();
	}
}
