package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Decompõe uma parcela da ação nominal da parede; não acrescenta carga à viga global. */
public class CalculadoraSolicitacoesVao {
	private final CalculadoraResistenciaVerga calculadoraResistenciaVerga = new CalculadoraResistenciaVerga();
	private static final String FONTE = "ABNT NBR 6120:2019, Tabela 2, p. 11, coluna sem revestimento; equilíbrio estático de dois apoios equivalentes.";
	private static final String HIPOTESE = "Faixa retangular de alvenaria sobre o vão, até a face inferior da laje quando informada; carga uniforme e reações laterais iguais. Não se presume arco de descarga.";
	private static final String LIMITACAO = "Parcela do peso nominal da parede já incluída na ação linear global, não carga adicional à viga. A comparação local da verga acrescenta seu peso próprio uma única vez; não inclui laje, cargas concentradas, apoios ou segurança global.";
	private static final BigDecimal PESO_ESPECIFICO_CONCRETO_ARMADO = new BigDecimal("25");

	public List<ElementoVao> calcular(Parede parede, List<Abertura> aberturas, List<ElementoVao> elementos,
		ResultadoRegraTecnica cargaParede, BigDecimal pesoPorAreaNominal, BigDecimal espessuraLaje) {
		List<ElementoVao> calculados = new ArrayList<>();
		BigDecimal topoAlvenaria = parede.altura().subtract(espessuraLaje == null ? BigDecimal.ZERO : espessuraLaje);
		for (ElementoVao elemento : elementos) {
			SolicitacaoElementoVao solicitacao = null;
			if (elemento.tipoElemento() == TipoElementoVao.CONTRAVERGA) {
				BigDecimal areaApoio = elemento.comprimento().multiply(elemento.espessuraAdotada());
				BigDecimal volume = areaApoio.multiply(elemento.altura());
				BigDecimal peso = volume.multiply(PESO_ESPECIFICO_CONCRETO_ARMADO);
				BigDecimal pressao = elemento.altura().multiply(PESO_ESPECIFICO_CONCRETO_ARMADO);
				var limite = new ResultadoLimiteCarga("NAO_SE_APLICA", peso, null, false,
					"APOIO_CONTINUO_CONTRAVERGA", "SINAPI AF_03/2024, função e geometria da contraverga.",
					"A contraverga está apoiada continuamente e distribui tensões locais; o modelo atual não possui vão estrutural nem carga externa correspondente para formar um limite de flexão comparável.");
				solicitacao = new SolicitacaoElementoVao("CONTRAVERGA-SOL-001",
					elemento.aplicavel() && elemento.cabeNaParede(), areaApoio, pressao, peso, null, null, limite,
					"Peso próprio = comprimento " + elemento.comprimento() + " m × espessura "
						+ elemento.espessuraAdotada() + " m × altura " + elemento.altura()
						+ " m × 25 kN/m³ = " + peso + " kN. Pressão média na base contínua = "
						+ peso + " kN / " + areaApoio + " m² = " + pressao + " kN/m².",
					"ABNT NBR 6120:2019, peso específico do concreto armado; geometria da peça calculada.",
					"Peça apoiada continuamente na alvenaria inferior; peso próprio distribuído uniformemente na base.",
					"A pressão média é uma ação local, sem verificação de resistência. Momento fletor, cortante e reação lateral exigem modelo de apoio e cargas locais que não foram informados; não se atribui à contraverga a carga da alvenaria acima do vão.");
			} else if (elemento.tipoElemento() == TipoElementoVao.VERGA) {
				Abertura abertura = aberturas.get(elemento.indiceAbertura() - 1);
				String motivo = motivoInaplicabilidade(elemento, abertura, aberturas, topoAlvenaria,
					cargaParede, pesoPorAreaNominal);
				if (motivo != null) {
					solicitacao = new SolicitacaoElementoVao("VERGA-SOL-001", false, null, null, null, null, null,
						new ResultadoLimiteCarga("DADOS_INSUFICIENTES", null, null, false,
							"PERFIL_INTERNO_VERGA_C20_2X6.3_CA50", "ABNT NBR 6118:2023 + Emenda 1:2026; SINAPI AF_03/2024.", motivo),
						motivo, FONTE, HIPOTESE, LIMITACAO);
				} else {
					BigDecimal alturaFaixa = topoAlvenaria.subtract(elemento.topo());
					BigDecimal area = abertura.largura().multiply(alturaFaixa);
					BigDecimal pesoPorArea = pesoPorAreaNominal;
					BigDecimal carga = pesoPorArea.multiply(area).setScale(6, RoundingMode.HALF_UP);
					BigDecimal reacao = carga.divide(new BigDecimal("2"));
					var limite = calculadoraResistenciaVerga.calcular(abertura.largura(),
						elemento.espessuraAdotada(), elemento.altura(), carga);
					solicitacao = new SolicitacaoElementoVao("VERGA-SOL-001", true, area, pesoPorArea,
						carga, reacao, reacao, limite,
						"Área tributária = largura livre do vão " + abertura.largura() + " m × altura de alvenaria acima da verga "
							+ alturaFaixa + " m = " + area + " m². P = " + pesoPorArea + " kN/m² × " + area
							+ " m² = " + carga + " kN. Apoios laterais: P/2 = " + reacao + " kN cada; soma = P.",
						FONTE, HIPOTESE, LIMITACAO);
				}
			}
			calculados.add(new ElementoVao(elemento.indiceAbertura(), elemento.tipoAbertura(),
				elemento.tipoElemento(), elemento.inicioHorizontal(), elemento.fimHorizontal(), elemento.base(),
				elemento.topo(), elemento.comprimento(), elemento.altura(), elemento.espessuraAdotada(),
				elemento.traspasse(), elemento.aplicavel(), elemento.cabeNaParede(),
				elemento.estadoVerificacaoEstrutural(), elemento.memoriaCalculo(), elemento.fonte(),
				elemento.limitacoes(), solicitacao));
		}
		return List.copyOf(calculados);
	}

	private String motivoInaplicabilidade(ElementoVao elemento, Abertura abertura, List<Abertura> aberturas,
		BigDecimal topoAlvenaria, ResultadoRegraTecnica cargaParede, BigDecimal pesoPorAreaNominal) {
		if (!elemento.aplicavel() || !elemento.cabeNaParede()) return "Peça fora do recorte geométrico controlado.";
		if (cargaParede == null || !cargaParede.aplicavel() || cargaParede.valor() == null
			|| pesoPorAreaNominal == null)
			return "Peso por área da alvenaria indisponível para esta configuração.";
		if (elemento.topo().compareTo(topoAlvenaria) >= 0)
			return "Não há faixa de alvenaria acima da verga e abaixo da laje.";
		for (Abertura outra : aberturas) {
			if (outra == abertura || !outra.possuiPosicaoInformada()) continue;
			boolean cruzaHorizontalmente = outra.inicioHorizontal().compareTo(abertura.fimHorizontal()) < 0
				&& outra.fimHorizontal().compareTo(abertura.inicioHorizontal()) > 0;
			boolean cruzaFaixaSuperior = outra.topo().compareTo(elemento.topo()) > 0
				&& outra.base().compareTo(topoAlvenaria) < 0;
			if (cruzaHorizontalmente && cruzaFaixaSuperior)
				return "Outra abertura intercepta a faixa de alvenaria acima do vão; a hipótese retangular não se aplica.";
		}
		return null;
	}
}
