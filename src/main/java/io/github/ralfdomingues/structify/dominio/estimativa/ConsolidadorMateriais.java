package io.github.ralfdomingues.structify.dominio.estimativa;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoElementoVao;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.PainelParede;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.PilarDistribuido;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Soma apenas parcelas da mesma grandeza e unidade, preservando a origem de cada consumo. */
public class ConsolidadorMateriais {
	private static final BigDecimal LITROS_POR_METRO_CUBICO = new BigDecimal("1000");
	private static final String FONTE_VAOS = "SINAPI, Caderno Técnico de Vergas, Contravergas e Fixação de Alvenaria, AF_03/2024, p. 54-67.";
	private static final String FONTE_CONCRETO = "CAIXA/SINAPI, Caderno Técnico Concretagem para Estruturas de Concreto Armado, composições para pilares, vigas e lajes C25: insumo concreto usinado bombeável C25, coeficiente 1,103 m³/m³; perdas incorporadas e sobras de 10,3%.";
	private static final BigDecimal COEFICIENTE_CONCRETO_C25 = new BigDecimal("1.103");

	public ConsolidacaoMateriais consolidar(EstimativaMaterial estimativa, List<ElementoVao> elementosVao,
		ResultadoDistribuicaoEstrutural distribuicao, EntradaViga entradaViga) {
		Map<String, List<ParcelaMaterial>> parcelasPorMaterial = new LinkedHashMap<>();
		Map<String, String> unidades = new LinkedHashMap<>();
		for (EstimativaComponente componente : estimativa.componentes()) {
			// A quantidade equivalente de tábuas é outra leitura das mesmas tábuas de fechamento.
			if (componente.componente().equals("Tábuas equivalentes de 30 cm")) continue;
			adicionar(parcelasPorMaterial, unidades, componente.componente(), componente.unidade(),
				new ParcelaMaterial("Parede", componente.quantidade(), componente.memoriaCalculo()
					+ detalhePerdas(componente),
					estimativa.memoriaCalculo(), componente.incidenciaPerda()));
		}
		for (ElementoVao elemento : elementosVao) {
			if (!elemento.aplicavel() || !elemento.cabeNaParede()) continue;
			CoeficientesVao coeficientes = coeficientes(elemento);
			String origem = (elemento.tipoElemento() == TipoElementoVao.VERGA ? "Verga " : "Contraverga ")
				+ elemento.indiceAbertura();
			String referencia = FONTE_VAOS + " Composição " + coeficientes.codigo + ".";
			adicionar(parcelasPorMaterial, unidades, "Peça pré-moldada de concreto armado", "L",
				new ParcelaMaterial(origem, elemento.comprimento().multiply(coeficientes.pecaPorMetro)
					.multiply(LITROS_POR_METRO_CUBICO),
					"Comprimento " + elemento.comprimento() + " m × " + coeficientes.pecaPorMetro
						+ " m³/m = " + elemento.comprimento().multiply(coeficientes.pecaPorMetro)
						+ " m³ × 1000 L/m³. Volume da peça na composição, com aço aproximado incorporado; não é volume de concreto comercial.",
					referencia, "Sem acréscimo de perda pelo Structify; a composição é usada como publicada."));
			adicionar(parcelasPorMaterial, unidades, "Argamassa de assentamento de peças 1:2:9", "L",
				new ParcelaMaterial(origem, elemento.comprimento().multiply(coeficientes.argamassaPorMetro)
					.multiply(LITROS_POR_METRO_CUBICO),
					"Comprimento " + elemento.comprimento() + " m × " + coeficientes.argamassaPorMetro
						+ " m³/m × 1000 L/m³.", referencia,
					(elemento.tipoElemento() == TipoElementoVao.CONTRAVERGA
						? "Perda incorporada no coeficiente SINAPI; sem acréscimo adicional."
						: "Perda não confirmada separadamente na composição da verga; sem acréscimo pelo Structify.")));
		}
		List<VolumeGeometricoSemComposicao> volumes = volumesSemComposicao(distribuicao, entradaViga);
		boolean composicaoC25 = entradaViga != null && entradaViga.fck() != null
			&& entradaViga.fck().compareTo(new BigDecimal("25")) == 0;
		if (composicaoC25) {
			for (VolumeGeometricoSemComposicao volume : volumes) {
				adicionar(parcelasPorMaterial, unidades, "Concreto usinado bombeável C25", "L",
					new ParcelaMaterial(volume.elemento(), volume.volume().multiply(COEFICIENTE_CONCRETO_C25)
						.multiply(LITROS_POR_METRO_CUBICO),
						volume.memoriaCalculo() + " Volume geométrico " + volume.volume()
							+ " m³ × 1,103 m³/m³ = " + volume.volume().multiply(COEFICIENTE_CONCRETO_C25)
							+ " m³ de concreto C25 × 1000 L/m³ = "
							+ volume.volume().multiply(COEFICIENTE_CONCRETO_C25).multiply(LITROS_POR_METRO_CUBICO)
							+ " L.", FONTE_CONCRETO,
						"10,3% de perdas incorporadas e sobras já no coeficiente SINAPI; sem acréscimo adicional."));
			}
		}
		List<TotalMaterial> totais = new ArrayList<>();
		parcelasPorMaterial.forEach((material, parcelas) -> totais.add(new TotalMaterial(material,
			unidades.get(material), parcelas.stream().map(ParcelaMaterial::quantidade)
				.reduce(BigDecimal.ZERO, BigDecimal::add), List.copyOf(parcelas))));
		return new ConsolidacaoMateriais(List.copyOf(totais), composicaoC25 ? List.of() : volumes,
			"Totais por material e unidade, sem somar grandezas diferentes. Concreto C25 considera somente concretagem com insumo usinado bombeável e perdas do SINAPI; armadura e formas dependem de detalhamento e não entram no total. Outros fck permanecem como volume geométrico até composição específica.");
	}

	private List<VolumeGeometricoSemComposicao> volumesSemComposicao(ResultadoDistribuicaoEstrutural distribuicao,
		EntradaViga entradaViga) {
		List<VolumeGeometricoSemComposicao> volumes = new ArrayList<>();
		for (PainelParede painel : distribuicao.paineis()) {
			if (painel.resultadoViga() == null) continue;
			var viga = painel.resultadoViga();
			volumes.add(new VolumeGeometricoSemComposicao("Viga " + painel.indice(),
				viga.vao().multiply(viga.largura()).multiply(viga.alturaAdotada()),
				"Vão × largura × altura adotada; armadura e formas não quantificadas."));
		}
		for (PilarDistribuido distribuido : distribuicao.pilares()) {
			if (distribuido.resultadoPilar() == null) continue;
			var pilar = distribuido.resultadoPilar();
			volumes.add(new VolumeGeometricoSemComposicao("Pilar " + distribuido.indice(),
				pilar.areaAdotada().multiply(pilar.alturaLivre()),
				"Área adotada × altura livre; armadura e formas não quantificadas."));
		}
		if (entradaViga != null && entradaViga.areaInfluenciaLaje() != null && entradaViga.espessuraLaje() != null) {
			volumes.add(new VolumeGeometricoSemComposicao("Laje (faixa de influência)",
				entradaViga.areaInfluenciaLaje().multiply(entradaViga.espessuraLaje()),
				"Área de influência × espessura; faixa de laje informada, armadura e formas não quantificadas."));
		}
		return List.copyOf(volumes);
	}

	private void adicionar(Map<String, List<ParcelaMaterial>> parcelas, Map<String, String> unidades,
		String material, String unidade, ParcelaMaterial parcela) {
		unidades.put(material, unidade);
		parcelas.computeIfAbsent(material, ignorado -> new ArrayList<>()).add(parcela);
	}

	private String detalhePerdas(EstimativaComponente componente) {
		StringBuilder detalhe = new StringBuilder();
		if (componente.metodoPerda() != null) detalhe.append(" Método de perda: ").append(componente.metodoPerda()).append(".");
		if (componente.percentualPerda() != null) detalhe.append(" Percentual: ").append(componente.percentualPerda()).append("%.");
		if (componente.fontePerda() != null) detalhe.append(" Fonte da perda: ").append(componente.fontePerda()).append(".");
		return detalhe.toString();
	}

	private CoeficientesVao coeficientes(ElementoVao elemento) {
		boolean verga = elemento.tipoElemento() == TipoElementoVao.VERGA;
		return switch (elemento.espessuraAdotada().stripTrailingZeros().toPlainString()) {
			case "0.1" -> new CoeficientesVao(verga ? "105037" : "105040", "0.010", "0.0013");
			case "0.15" -> new CoeficientesVao(verga ? "105036" : "105039", "0.015", "0.0015");
			case "0.2" -> new CoeficientesVao(verga ? "105035" : "105038", "0.021", "0.0019");
			default -> throw new IllegalArgumentException("Espessura de peça sem composição SINAPI controlada");
		};
	}

	private record CoeficientesVao(String codigo, BigDecimal pecaPorMetro, BigDecimal argamassaPorMetro) {
		private CoeficientesVao(String codigo, String peca, String argamassa) {
			this(codigo, new BigDecimal(peca), new BigDecimal(argamassa));
		}
	}
}
