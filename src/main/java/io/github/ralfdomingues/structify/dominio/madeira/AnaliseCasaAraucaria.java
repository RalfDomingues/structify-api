package io.github.ralfdomingues.structify.dominio.madeira;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.RegraDistribuicaoPaineis;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.ComposicaoMadeiraTradicional;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.GeometriaMadeira;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.InventarioVedacaoMadeira;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.ResultadoVedacaoMadeiraPainel;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Compoe o trecho de Casa de Araucaria sem usar calculadoras de concreto. */
public final class AnaliseCasaAraucaria {
	private static final BigDecimal PESO_ESPECIFICO = new BigDecimal("5.3955");
	private static final BigDecimal LARGURA_VIGA = new BigDecimal("0.10");
	private static final BigDecimal ALTURA_VIGA = new BigDecimal("0.34");
	private final RegraDistribuicaoPaineis distribuicao = new RegraDistribuicaoPaineis();
	private final CalculadoraEstruturaMadeira calculadora = new CalculadoraEstruturaMadeira();
	private final CalculadoraPisoMadeira calculadoraPiso = new CalculadoraPisoMadeira();

	public ResultadoCasaAraucaria calcular(Parede parede, List<Abertura> aberturas,
		BigDecimal larguraPilar) {
		return calcular(parede, aberturas, larguraPilar, true, null);
	}

	public ResultadoCasaAraucaria calcular(Parede parede, List<Abertura> aberturas,
		BigDecimal larguraPilar, EntradaPiso piso) {
		return calcular(parede, aberturas, larguraPilar, true, piso);
	}

	public ResultadoCasaAraucaria calcular(Parede parede, List<Abertura> aberturas,
		BigDecimal larguraPilar, boolean incluirEsteiosIntermediarios, EntradaPiso piso) {
		return calcular(parede, aberturas, larguraPilar, incluirEsteiosIntermediarios, piso, null, null);
	}

	public ResultadoCasaAraucaria calcular(Parede parede, List<Abertura> aberturas,
		BigDecimal larguraPilar, boolean incluirEsteiosIntermediarios, EntradaPiso piso,
		BigDecimal cargaPermanenteCompartilhada, BigDecimal cargaVariavelCompartilhada) {
		if (larguraPilar == null || larguraPilar.signum() <= 0) {
			throw new AnaliseGeometricaInvalidaException("Informe a largura inicial dos pilares de madeira");
		}
		boolean pisoCompartilhado = cargaPermanenteCompartilhada != null || cargaVariavelCompartilhada != null;
		if (pisoCompartilhado && (piso != null || cargaPermanenteCompartilhada == null
			|| cargaVariavelCompartilhada == null || cargaPermanenteCompartilhada.signum() < 0
			|| cargaVariavelCompartilhada.signum() < 0)) {
			throw new AnaliseGeometricaInvalidaException("Informe as duas parcelas não negativas do piso compartilhado sem duplicar o piso individual");
		}
		int quantidade = incluirEsteiosIntermediarios
			? distribuicao.calcularQuantidadePaineis(parede.comprimento()) : 1;
		BigDecimal vao = parede.comprimento().divide(BigDecimal.valueOf(quantidade), 8, RoundingMode.HALF_UP);
		List<BigDecimal> eixos = new ArrayList<>();
		for (int indice = 0; indice <= quantidade; indice++) {
			eixos.add(indice == quantidade ? parede.comprimento() : vao.multiply(BigDecimal.valueOf(indice)));
		}
		List<ResultadoCasaAraucaria.Painel> paineis = new ArrayList<>();
		List<BigDecimal> pesos = new ArrayList<>();
		BigDecimal volumeVedacao = BigDecimal.ZERO;
		BigDecimal metadePilar = larguraPilar.divide(BigDecimal.valueOf(2), 12, RoundingMode.HALF_UP);
		var vaos = GeometriaMadeira.posicionarAberturas(aberturas);
		for (int indice = 0; indice < quantidade; indice++) {
			BigDecimal inicio = eixos.get(indice);
			BigDecimal fim = eixos.get(indice + 1);
			BigDecimal inicioVedacao = inicio.add(indice == 0 ? larguraPilar : metadePilar);
			BigDecimal fimVedacao = fim.subtract(indice == quantidade - 1 ? larguraPilar : metadePilar);
			if (inicioVedacao.compareTo(fimVedacao) >= 0) {
				throw new AnaliseGeometricaInvalidaException(
					"A largura dos pilares não deixa espaço para a vedação; reduza a seção ou revise o comprimento");
			}
			for (var abertura : vaos) {
				if (abertura.inicio().compareTo(fim) < 0 && abertura.fim().compareTo(inicio) > 0
					&& (abertura.inicio().compareTo(inicioVedacao) < 0
						|| abertura.fim().compareTo(fimVedacao) > 0)) {
					throw new AnaliseGeometricaInvalidaException(
						"Uma abertura atravessa pilar ou junta do painel de madeira; reposicione o vão");
				}
			}
			var vedacao = InventarioVedacaoMadeira.calcularTrecho(parede, aberturas,
				ComposicaoMadeiraTradicional.parametros(parede), inicioVedacao, fimVedacao);
			BigDecimal peso = vedacao.volumeTotal().multiply(PESO_ESPECIFICO);
			BigDecimal q = peso.divide(fim.subtract(inicio), 12, RoundingMode.HALF_UP);
			var resultadoVedacao = new ResultadoVedacaoMadeiraPainel(vedacao.areaTabuas(),
				vedacao.metrosMataJuntas(), vedacao.quantidadeTabuas(parede.altura(), new BigDecimal("0.30")),
				vedacao.quantidadeMataJuntas(), vedacao.volumeTabuas(), vedacao.volumeMataJuntas(),
				vedacao.volumeTotal(), peso, q,
				"Trecho entre as faces dos esteios: " + inicioVedacao + " a " + fimVedacao
					+ " m; peso = volume instalado × 5,3955 kN/m³; q = peso / vão nominal do baldrame.",
				"Szucs e Batista (2007); Batista (2007); IPT, ficha pinho-do-paraná.",
				"Espessura da mata-junta proporcional à parede, com referência provisória de 1,2 cm para parede de 10 cm; ligações e estabilidade não verificadas.");
			paineis.add(new ResultadoCasaAraucaria.Painel(indice + 1, inicio, fim,
				inicioVedacao, fimVedacao, resultadoVedacao));
			pesos.add(peso);
			volumeVedacao = volumeVedacao.add(vedacao.volumeTotal());
		}
		var parametros = new InventarioEstruturaMadeira.Parametros(LARGURA_VIGA, ALTURA_VIGA,
			larguraPilar, larguraPilar, PESO_ESPECIFICO);
		var inventario = InventarioEstruturaMadeira.calcular(eixos, parede.altura(), parametros);
		var resultadoPiso = piso == null ? null : calculadoraPiso.calcular(parede.comprimento(),
			piso.profundidade(), piso.espessura(), piso.tipoUso(), piso.sobrecargaPersonalizada(), eixos,
			piso.apoiosIntermediarios());
		var solicitacoes = pisoCompartilhado
			? calculadora.calcular(inventario, pesos,
				cargasCompartilhadasPorPainel(eixos, parede.comprimento(), cargaPermanenteCompartilhada),
				cargasCompartilhadasPorPainel(eixos, parede.comprimento(), cargaVariavelCompartilhada))
			: resultadoPiso == null ? calculadora.calcular(inventario, pesos)
				: calculadora.calcular(inventario, pesos,
					resultadoPiso.reacoesPermanentesNoFrechalPorPainel(),
					resultadoPiso.reacoesVariaveisNoFrechalPorPainel());
		return new ResultadoCasaAraucaria(List.copyOf(paineis), inventario, solicitacoes, resultadoPiso,
			volumeVedacao, volumeVedacao.add(inventario.volumeTotal())
				.add(resultadoPiso == null ? BigDecimal.ZERO : resultadoPiso.volumeTotal()),
			"Szucs e Batista (2007); Batista (2007), seções 3.5.2–3.5.5; IPT, ficha pinho-do-paraná.",
			"Baldrames e frechais 10 × 34 cm; pilares quadrados com largura informada. "
				+ (incluirEsteiosIntermediarios ? "A faixa de vãos de 3 a 7 m e alvo de 4,5 m é somente referência de distribuição, não vão seguro para madeira."
					: "Sem esteios intermediários, o vão completo permanece entre os dois apoios extremos e não representa vão seguro para madeira."),
			"Não verifica capacidade resistente, flecha, estabilidade, ligações, contraventamento, umidade ou fundações. "
				+ (pisoCompartilhado ? "A parede recebe a parcela de carga atribuída aos seus frechais na malha compartilhada, distribuída proporcionalmente ao comprimento dos painéis. "
					+ "A orientação unidirecional dos barrotes e as áreas tributárias são hipóteses geométricas preliminares; reações em esteios físicos compartilhados ainda não são agregadas."
					: resultadoPiso == null ? "Piso superior ausente desta análise."
					: "O outro apoio dos barrotes superiores não integra os pilares desta parede."));
	}

	private List<BigDecimal> cargasCompartilhadasPorPainel(List<BigDecimal> eixos,
		BigDecimal comprimento, BigDecimal cargaParede) {
		List<BigDecimal> cargas = new ArrayList<>();
		for (int indice = 1; indice < eixos.size(); indice++) {
			cargas.add(cargaParede.multiply(eixos.get(indice).subtract(eixos.get(indice - 1)))
				.divide(comprimento, 12, RoundingMode.HALF_UP));
		}
		return cargas;
	}

	public record EntradaPiso(BigDecimal profundidade, BigDecimal espessura,
		String tipoUso, BigDecimal sobrecargaPersonalizada, List<BigDecimal> apoiosIntermediarios) {
		public EntradaPiso {
			apoiosIntermediarios = apoiosIntermediarios == null ? List.of() : List.copyOf(apoiosIntermediarios);
		}
		public EntradaPiso(BigDecimal profundidade, BigDecimal espessura, String tipoUso,
			BigDecimal sobrecargaPersonalizada) {
			this(profundidade, espessura, tipoUso, sobrecargaPersonalizada, List.of());
		}
	}
}
