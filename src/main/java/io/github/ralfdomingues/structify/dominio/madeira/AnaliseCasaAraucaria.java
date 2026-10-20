package io.github.ralfdomingues.structify.dominio.madeira;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import java.math.BigDecimal;
import java.util.List;

/** Compoe o trecho de Casa de Araucaria sem usar calculadoras de concreto. */
public final class AnaliseCasaAraucaria {
	private static final BigDecimal PESO_ESPECIFICO = new BigDecimal("5.3955");
	private static final BigDecimal LARGURA_VIGA = new BigDecimal("0.10");
	private static final BigDecimal ALTURA_VIGA = new BigDecimal("0.38");
	private final DistribuidorPaineisCasaAraucaria distribuidorPaineis = new DistribuidorPaineisCasaAraucaria();
	private final ValidadorEntradaCasaAraucaria validadorEntrada = new ValidadorEntradaCasaAraucaria();
	private final CalculadorSolicitacoesCasaAraucaria calculadorSolicitacoes = new CalculadorSolicitacoesCasaAraucaria();
	private final CalculadoraPisoMadeira calculadoraPiso = new CalculadoraPisoMadeira();
	private final MontadorPaineisCasaAraucaria montadorPaineis = new MontadorPaineisCasaAraucaria();
	private final MontadorResultadoCasaAraucaria montadorResultado = new MontadorResultadoCasaAraucaria();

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
		return calcular(parede, aberturas, larguraPilar, incluirEsteiosIntermediarios, piso,
			cargaPermanenteCompartilhada, cargaVariavelCompartilhada, List.of());
	}

	public ResultadoCasaAraucaria calcular(Parede parede, List<Abertura> aberturas,
		BigDecimal larguraPilar, boolean incluirEsteiosIntermediarios, EntradaPiso piso,
		BigDecimal cargaPermanenteCompartilhada, BigDecimal cargaVariavelCompartilhada,
		List<BigDecimal> apoiosIntermediarios) {
		boolean pisoCompartilhado = validadorEntrada.validar(larguraPilar, piso != null,
			cargaPermanenteCompartilhada, cargaVariavelCompartilhada);
		List<BigDecimal> eixos = distribuidorPaineis.eixos(parede.comprimento(),
			incluirEsteiosIntermediarios, apoiosIntermediarios);
		var montagemPaineis = montadorPaineis.montar(parede, aberturas, larguraPilar, eixos);
		List<ResultadoCasaAraucaria.Painel> paineis = montagemPaineis.paineis();
		List<BigDecimal> pesos = montagemPaineis.pesos();
		BigDecimal volumeVedacao = montagemPaineis.volumeVedacao();
		var parametros = new InventarioEstruturaMadeira.Parametros(LARGURA_VIGA, ALTURA_VIGA,
			larguraPilar, larguraPilar, PESO_ESPECIFICO);
		var inventario = InventarioEstruturaMadeira.calcular(eixos, parede.altura(), parametros);
		var resultadoPiso = piso == null ? null : calculadoraPiso.calcular(parede.comprimento(),
			piso.profundidade(), piso.espessura(), piso.tipoUso(), piso.sobrecargaPersonalizada(), eixos,
			piso.apoiosIntermediarios());
		var solicitacoes = calculadorSolicitacoes.calcular(inventario, pesos, distribuidorPaineis,
			eixos, parede.comprimento(), pisoCompartilhado, cargaPermanenteCompartilhada,
			cargaVariavelCompartilhada, resultadoPiso);
		return montadorResultado.montar(paineis, inventario, solicitacoes, resultadoPiso,
			volumeVedacao, incluirEsteiosIntermediarios, pisoCompartilhado);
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
