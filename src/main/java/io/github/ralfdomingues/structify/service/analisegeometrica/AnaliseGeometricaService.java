package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.estimativa.CalculadoraEstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaComponente;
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
	private final io.github.ralfdomingues.structify.dominio.madeira.AnaliseCasaAraucaria analiseCasaAraucaria =
		new io.github.ralfdomingues.structify.dominio.madeira.AnaliseCasaAraucaria();

	public ResultadoAnaliseGeometrica reconciliarCasaAraucaria(ResultadoAnaliseGeometrica base,
		BigDecimal comprimento, BigDecimal altura, BigDecimal espessura,
		io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria casa) {
		BigDecimal area = BigDecimal.ZERO;
		BigDecimal metros = BigDecimal.ZERO;
		BigDecimal volumeTabuas = BigDecimal.ZERO;
		BigDecimal volumeMataJuntas = BigDecimal.ZERO;
		for (var painel : casa.paineis()) {
			var vedacao = painel.vedacao();
			area = area.add(vedacao.areaTabuas());
			metros = metros.add(vedacao.metrosMataJuntas());
			volumeTabuas = volumeTabuas.add(vedacao.volumeTabuas());
			volumeMataJuntas = volumeMataJuntas.add(vedacao.volumeMataJuntas());
		}
		Parede parede = new Parede(comprimento, altura, espessura);
		var inventario = new InventarioVedacaoMadeira.Resultado(area, metros, volumeTabuas,
			volumeMataJuntas, volumeTabuas.add(volumeMataJuntas), List.of());
		var estimativa = calculadoraEstimativaMaterial.estimarMadeira(parede,
			Material.TABUA_E_MATA_JUNTA, inventario,
			"Fechamento recortado nas faces dos esteios de madeira; peças estruturais têm inventário separado.");
		BigDecimal totalTabuas = casa.paineis().stream()
			.map(painel -> BigDecimal.valueOf(painel.vedacao().quantidadeTabuas()))
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal totalMataJuntas = casa.paineis().stream()
			.map(painel -> BigDecimal.valueOf(painel.vedacao().quantidadeMataJuntas()))
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		List<EstimativaComponente> componentesReconciliados = estimativa.componentes().stream()
			.map(componente -> {
				BigDecimal quantidade = componente.componente().equals("Tábuas verticais de fechamento")
					? totalTabuas : componente.componente().equals("Mata-juntas nas duas faces")
						? totalMataJuntas : componente.quantidade();
				String memoria = componente.componente().equals("Tábuas verticais de fechamento")
					? "Soma das tábuas inteiras calculadas por painel, sem reaproveitamento de cortes: "
						+ totalTabuas.toPlainString() + " un. " + componente.memoriaCalculo()
					: componente.memoriaCalculo();
				return new EstimativaComponente(componente.componente(), quantidade, componente.unidade(),
					memoria, componente.metodoPerda(), componente.percentualPerda(),
					componente.fontePerda(), componente.incidenciaPerda());
			})
			.toList();
		estimativa = new EstimativaMaterial(estimativa.codigoMaterial(), estimativa.nomeMaterial(), totalTabuas,
			estimativa.unidade(), estimativa.percentualPerda(), estimativa.memoriaCalculo(),
			componentesReconciliados, estimativa.aplicavel(), estimativa.motivoNaoAplicabilidade(), estimativa.aviso());
		var consolidacaoBase = consolidadorMateriais.consolidar(estimativa, List.of(),
			base.distribuicaoEstrutural(), null);
		List<io.github.ralfdomingues.structify.dominio.estimativa.TotalMaterial> totais =
			new ArrayList<>(consolidacaoBase.totais().stream()
				.filter(total -> !total.material().equals("Tábuas verticais de fechamento")
					&& !total.material().equals("Mata-juntas nas duas faces")).toList());
		adicionarTotalUnidades(totais, "Tábuas verticais de fechamento", casa.paineis().stream()
			.map(painel -> new io.github.ralfdomingues.structify.dominio.estimativa.ParcelaMaterial(
				"Painel " + painel.indice(), BigDecimal.valueOf(painel.vedacao().quantidadeTabuas()),
				"Tábuas de 30 cm equivalentes necessárias no painel, arredondadas para cima.",
				painel.vedacao().fonte(), "Sem reaproveitamento de cortes entre painéis."))
			.toList());
		adicionarTotalUnidades(totais, "Mata-juntas das faces interna e externa", casa.paineis().stream()
			.map(painel -> new io.github.ralfdomingues.structify.dominio.estimativa.ParcelaMaterial(
				"Painel " + painel.indice(), BigDecimal.valueOf(painel.vedacao().quantidadeMataJuntas()),
				"Trechos físicos de mata-junta do inventário, interrompidos pelas aberturas.",
				painel.vedacao().fonte(), "Cada trecho é contado como uma unidade; sem plano de reaproveitamento de cortes."))
			.toList());
		for (var tipo : io.github.ralfdomingues.structify.dominio.madeira.InventarioEstruturaMadeira.TipoPeca.values()) {
			var pecas = casa.inventarioEstrutura().pecasDoTipo(tipo);
			if (pecas.isEmpty()) continue;
			String nome = switch (tipo) {
				case BALDRAME -> "Baldrames de madeira";
				case FRECHAL -> "Frechais de madeira";
				case PILAR -> "Esteios de madeira";
			};
			adicionarTotalUnidades(totais, nome, pecas.stream().map(peca ->
				new io.github.ralfdomingues.structify.dominio.estimativa.ParcelaMaterial(
					nome + " " + peca.indice(), BigDecimal.ONE,
					"Uma peça geométrica; comprimento " + (tipo == io.github.ralfdomingues.structify.dominio.madeira.InventarioEstruturaMadeira.TipoPeca.PILAR ? peca.altura() : peca.comprimento()) + " m.",
					casa.fonte(), "Peça geométrica sem emendas ou plano de corte comercial.")).toList());
		}
		if (casa.pisoSuperior() != null) {
			var piso = casa.pisoSuperior();
			BigDecimal quantidadeAssoalho = piso.profundidade().divide(new BigDecimal("0.30"), 0, RoundingMode.CEILING);
			adicionarTotalUnidades(totais, "Tábuas de assoalho superior", List.of(
					new io.github.ralfdomingues.structify.dominio.estimativa.ParcelaMaterial("Piso superior",
						quantidadeAssoalho, "Profundidade / módulo provisório de 0,30 m, arredondado para cima; tábuas orientadas no comprimento da parede.", piso.fonte(),
						"Hipótese comercial provisória, sem reaproveitamento de cortes.")));
			adicionarTotalUnidades(totais, "Barrotes do piso superior",
				piso.barrotes().stream().map(barrote ->
					new io.github.ralfdomingues.structify.dominio.estimativa.ParcelaMaterial(
						"Barrote " + barrote.indice(), BigDecimal.ONE,
						"Uma peça geométrica de 6 × 10 cm vencendo a profundidade do piso.", piso.fonte(),
						"Peça geométrica sem emendas ou plano de corte comercial.")).toList());
		}
		var consolidacao = new io.github.ralfdomingues.structify.dominio.estimativa.ConsolidacaoMateriais(
			List.copyOf(totais), consolidacaoBase.volumesSemComposicao(),
			"Peças de madeira consolidadas em unidades inteiras; dimensões e volumes permanecem na memória. Sem plano otimizado de cortes ou verificação resistente.");
		var regraOriginal = base.resultadosRegrasTecnicas().getFirst();
		BigDecimal pesoVedacao = casa.paineis().stream().map(painel -> painel.vedacao().pesoProprio())
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal q = pesoVedacao.divide(comprimento, 8, RoundingMode.HALF_UP);
		var regra = new io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica(
			regraOriginal.codigoRegra(), regraOriginal.nome(), regraOriginal.nivel(), true,
			"Peso próprio somente da vedação instalada entre as faces dos pilares de madeira.",
			q, "kN/m", "Soma dos pesos dos painéis / comprimento total = " + pesoVedacao
				+ " kN / " + comprimento + " m.", regraOriginal.fonte(), regraOriginal.limitacoes(),
			regraOriginal.versao(), regraOriginal.interpretacao(), regraOriginal.motivoAplicabilidade(),
			regraOriginal.referenciaAtualRelacionada(), regraOriginal.confiabilidadeRegra(),
			regraOriginal.estadoVerificacaoEstrutural(), regraOriginal.grandeza(),
			regraOriginal.elementoAnalisado(), regraOriginal.trechoAtuacao(),
			regraOriginal.naturezaResultado());
		var ressalvas = new ArrayList<String>();
		if (casa.paineis().size() == 1 && comprimento.compareTo(new BigDecimal("7")) > 0)
			ressalvas.add("O vão único supera a faixa geométrica preliminar de 7 m; considere esteios intermediários e avaliação estrutural profissional.");
		if (casa.pisoSuperior() != null && casa.pisoSuperior().sobrecargaUsoPorArea().signum() == 0)
			ressalvas.add("Nenhuma sobrecarga de uso foi atribuída ao piso superior; selecione um uso antes de interpretar as reações como cenário de ocupação.");
		if (estimativa.aviso() != null && !estimativa.aviso().isBlank()) ressalvas.add(estimativa.aviso());
		boolean configuracaoCoerente = ressalvas.isEmpty();
		var avaliacao = new io.github.ralfdomingues.structify.dominio.avaliacao.AvaliacaoConfiguracao(
			configuracaoCoerente
				? io.github.ralfdomingues.structify.dominio.avaliacao.EstadoAvaliacao.CONFIGURACAO_COERENTE
				: io.github.ralfdomingues.structify.dominio.avaliacao.EstadoAvaliacao.CONFIGURACAO_COM_RESSALVAS,
			configuracaoCoerente ? "Configuração coerente" : "Configuração com ressalvas",
			configuracaoCoerente
				? "Nenhum impedimento foi encontrado pelos critérios implementados e aplicáveis a este cenário. Isso não representa aprovação estrutural."
				: "A análise foi concluída, mas há pontos de atenção nos critérios mapeados.",
			List.of(), List.copyOf(ressalvas), List.of(
				"Vedação, baldrames, frechais e pilares de madeira possuem inventários separados.",
				"Reações das vigas foram transmitidas aos pilares correspondentes.",
				"Hipóteses geométricas e limites de verificação permanecem registrados nas memórias dos elementos."));
		return new ResultadoAnaliseGeometrica(base.area(), base.volume(), base.areaBruta(),
			base.areaPortas(), base.areaJanelas(), base.areaAberturas(), base.areaLiquida(),
			base.memoriaCalculoAberturas(), estimativa, List.of(regra),
			base.distribuicaoEstrutural(), avaliacao, base.elementosVao(), consolidacao);
	}

	private void adicionarTotalUnidades(List<io.github.ralfdomingues.structify.dominio.estimativa.TotalMaterial> totais,
		String material, List<io.github.ralfdomingues.structify.dominio.estimativa.ParcelaMaterial> parcelas) {
		BigDecimal quantidade = parcelas.stream().map(io.github.ralfdomingues.structify.dominio.estimativa.ParcelaMaterial::quantidade)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		totais.add(new io.github.ralfdomingues.structify.dominio.estimativa.TotalMaterial(
			material, "un", quantidade, List.copyOf(parcelas)));
	}

	public io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria calcularCasaAraucaria(
		BigDecimal comprimento, BigDecimal altura, BigDecimal espessura, String codigoMaterial,
		List<Abertura> aberturas, BigDecimal larguraPilar, boolean incluirEsteiosIntermediarios,
		io.github.ralfdomingues.structify.dominio.madeira.AnaliseCasaAraucaria.EntradaPiso piso) {
		if (Material.buscarPorCodigo(codigoMaterial).orElseThrow(() ->
			new MaterialNaoEncontradoException(codigoMaterial)) != Material.TABUA_E_MATA_JUNTA) {
			throw new AnaliseGeometricaInvalidaException("Estrutura de madeira exige vedação de tábuas e mata-juntas");
		}
		Parede parede = new Parede(comprimento, altura, espessura);
		parede.validarEncaixeAberturas(aberturas, false);
		GeometriaMadeira.validarVaosResolvidos(parede, aberturas);
		return analiseCasaAraucaria.calcular(parede, aberturas, larguraPilar, incluirEsteiosIntermediarios, piso);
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
			resultadosRegras.getFirst(), regraCargaLinearParede.pesoPorAreaNominal(parede, material),
			entradaViga == null ? null : entradaViga.espessuraLaje());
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
					inventario.metrosMataJuntas(), inventario.quantidadeTabuas(parede.altura(), new BigDecimal("0.30")),
					inventario.quantidadeMataJuntas(), inventario.volumeTabuas(), inventario.volumeMataJuntas(),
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
