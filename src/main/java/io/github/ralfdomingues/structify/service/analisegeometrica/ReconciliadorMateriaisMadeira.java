package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.dominio.avaliacao.AvaliacaoConfiguracao;
import io.github.ralfdomingues.structify.dominio.avaliacao.EstadoAvaliacao;
import io.github.ralfdomingues.structify.dominio.estimativa.CalculadoraEstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaComponente;
import io.github.ralfdomingues.structify.dominio.estimativa.consolidacao.ConsolidadorMateriais;
import io.github.ralfdomingues.structify.dominio.estimativa.ConsolidacaoMateriais;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.InventarioVedacaoMadeira;
import io.github.ralfdomingues.structify.dominio.estimativa.ParcelaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.TotalMaterial;
import io.github.ralfdomingues.structify.dominio.madeira.InventarioEstruturaMadeira;
import io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Reconcilia o inventário e a consolidação de materiais da Casa de Araucária. */
public final class ReconciliadorMateriaisMadeira {
    private final CalculadoraEstimativaMaterial calculadoraEstimativaMaterial = new CalculadoraEstimativaMaterial();
    private final ConsolidadorMateriais consolidadorMateriais = new ConsolidadorMateriais();
	public ResultadoAnaliseGeometrica reconciliar(ResultadoAnaliseGeometrica base,
		BigDecimal comprimento, BigDecimal altura, BigDecimal espessura,
		ResultadoCasaAraucaria casa) {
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
		List<TotalMaterial> totais =
			new ArrayList<>(consolidacaoBase.totais().stream()
				.filter(total -> !total.material().equals("Tábuas verticais de fechamento")
					&& !total.material().equals("Mata-juntas nas duas faces")).toList());
		adicionarTotalUnidades(totais, "Tábuas verticais de fechamento", casa.paineis().stream()
			.map(painel -> new ParcelaMaterial(
				"Painel " + painel.indice(), BigDecimal.valueOf(painel.vedacao().quantidadeTabuas()),
				"Tábuas de 30 cm equivalentes necessárias no painel, arredondadas para cima.",
				painel.vedacao().fonte(), "Sem reaproveitamento de cortes entre painéis."))
			.toList());
		adicionarTotalUnidades(totais, "Mata-juntas das faces interna e externa", casa.paineis().stream()
			.map(painel -> new ParcelaMaterial(
				"Painel " + painel.indice(), BigDecimal.valueOf(painel.vedacao().quantidadeMataJuntas()),
				"Trechos físicos de mata-junta do inventário, interrompidos pelas aberturas.",
				painel.vedacao().fonte(), "Cada trecho é contado como uma unidade; sem plano de reaproveitamento de cortes."))
			.toList());
		for (var tipo : InventarioEstruturaMadeira.TipoPeca.values()) {
			var pecas = casa.inventarioEstrutura().pecasDoTipo(tipo);
			if (pecas.isEmpty()) continue;
			String nome = switch (tipo) {
				case BALDRAME -> "Baldrames de madeira";
				case FRECHAL -> "Frechais de madeira";
				case PILAR -> "Esteios de madeira";
			};
			adicionarTotalUnidades(totais, nome, pecas.stream().map(peca ->
				new ParcelaMaterial(
					nome + " " + peca.indice(), BigDecimal.ONE,
					"Uma peça geométrica; comprimento " + (tipo == InventarioEstruturaMadeira.TipoPeca.PILAR ? peca.altura() : peca.comprimento()) + " m.",
					casa.fonte(), "Peça geométrica sem emendas ou plano de corte comercial.")).toList());
		}
		if (casa.pisoSuperior() != null) {
			var piso = casa.pisoSuperior();
			BigDecimal quantidadeAssoalho = piso.profundidade().divide(new BigDecimal("0.30"), 0, RoundingMode.CEILING);
			adicionarTotalUnidades(totais, "Tábuas de assoalho superior", List.of(
					new ParcelaMaterial("Piso superior",
						quantidadeAssoalho, "Profundidade / módulo provisório de 0,30 m, arredondado para cima; tábuas orientadas no comprimento da parede.", piso.fonte(),
						"Hipótese comercial provisória, sem reaproveitamento de cortes.")));
			adicionarTotalUnidades(totais, "Barrotes do piso superior",
				piso.barrotes().stream().map(barrote ->
					new ParcelaMaterial(
						"Barrote " + barrote.indice(), BigDecimal.ONE,
						"Uma peça geométrica de 6 × 10 cm vencendo a profundidade do piso.", piso.fonte(),
						"Peça geométrica sem emendas ou plano de corte comercial.")).toList());
		}
		var consolidacao = new ConsolidacaoMateriais(
			List.copyOf(totais), consolidacaoBase.volumesSemComposicao(),
			"Peças de madeira consolidadas em unidades inteiras; dimensões e volumes permanecem na memória. Sem plano otimizado de cortes ou verificação resistente.");
		var regraOriginal = base.resultadosRegrasTecnicas().getFirst();
		BigDecimal pesoVedacao = casa.paineis().stream().map(painel -> painel.vedacao().pesoProprio())
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal q = pesoVedacao.divide(comprimento, 8, RoundingMode.HALF_UP);
		var regra = new ResultadoRegraTecnica(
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
		var avaliacao = new AvaliacaoConfiguracao(
			configuracaoCoerente
				? EstadoAvaliacao.CONFIGURACAO_COERENTE
				: EstadoAvaliacao.CONFIGURACAO_COM_RESSALVAS,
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

private void adicionarTotalUnidades(List<TotalMaterial> totais,
		String material, List<ParcelaMaterial> parcelas) {
		BigDecimal quantidade = parcelas.stream().map(ParcelaMaterial::quantidade)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		totais.add(new TotalMaterial(
			material, "un", quantidade, List.copyOf(parcelas)));
	}
}
