package io.github.ralfdomingues.structify.dominio.avaliacao;

import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.regratecnica.NivelResultadoRegra;
import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoElementoVao;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class AvaliadorConfiguracao {
	private static final BigDecimal AFASTAMENTO_ELEMENTO_ATE_PILAR = new BigDecimal("0.05");
	public AvaliacaoConfiguracao avaliar(EstimativaMaterial estimativa, List<ResultadoRegraTecnica> regras,
		ResultadoDistribuicaoEstrutural distribuicao, boolean vigaSolicitada, boolean pilarSolicitado) {
		return avaliar(estimativa, regras, distribuicao, List.of(), vigaSolicitada, pilarSolicitado);
	}

	public AvaliacaoConfiguracao avaliar(EstimativaMaterial estimativa, List<ResultadoRegraTecnica> regras,
		ResultadoDistribuicaoEstrutural distribuicao, List<Abertura> aberturas, boolean vigaSolicitada, boolean pilarSolicitado) {
		return avaliar(estimativa, regras, distribuicao, aberturas, List.of(), vigaSolicitada, pilarSolicitado);
	}

	public AvaliacaoConfiguracao avaliar(EstimativaMaterial estimativa, List<ResultadoRegraTecnica> regras,
		ResultadoDistribuicaoEstrutural distribuicao, List<Abertura> aberturas, List<ElementoVao> elementosVao,
		boolean vigaSolicitada, boolean pilarSolicitado) {
		List<String> impedimentos = new ArrayList<>();
		List<String> ressalvas = new ArrayList<>();
		List<String> atendidos = new ArrayList<>();
		boolean vedacaoMadeira = distribuicao.paineis().stream()
			.anyMatch(painel -> painel.resultadoVedacaoMadeira() != null);

		atendidos.add("Geometria da parede e das aberturas calculada sem conflitos.");
		if (!pilarSolicitado && !vigaSolicitada)
			atendidos.add("Parede contínua, sem juntas estruturais internas propostas.");
		else if (!pilarSolicitado)
			atendidos.add("Parede mantida como um único trecho preliminar porque não há pilares configurados.");
		else if (distribuicao.quantidadePaineis() > 1)
			atendidos.add("Parede dividida em " + distribuicao.quantidadePaineis() + " painéis dentro da faixa adotada.");
		else atendidos.add("Comprimento compatível com um único painel no modelo adotado.");

		for (int indice = 0; indice < aberturas.size(); indice++) {
			Abertura abertura = aberturas.get(indice);
			String identificacao = (abertura.tipo() == TipoAbertura.PORTA
				? "Porta " : "Janela ") + (indice + 1);
			if (!abertura.possuiPosicaoInformada()) continue;
			var juntasConflitantes = distribuicao.paineis().stream().map(painel -> painel.fim())
				.filter(posicao -> posicao.compareTo(abertura.inicioHorizontal()) > 0 && posicao.compareTo(abertura.fimHorizontal()) < 0)
				.toList();
			if (!juntasConflitantes.isEmpty())
				impedimentos.add(identificacao + " atravessa uma junta de painéis e precisa ser movida."
					+ " Posição atual: entre " + abertura.inicioHorizontal() + " m e " + abertura.fimHorizontal() + " m.");
			var pilaresConflitantes = distribuicao.pilares().stream()
				.filter(pilar -> sobrepoeHorizontalmente(abertura.inicioHorizontal(), abertura.fimHorizontal(),
					pilar.inicioHorizontal(), pilar.fimHorizontal())).toList();
			if (!pilaresConflitantes.isEmpty())
				impedimentos.add(identificacao + " atravessa a seção física de um pilar e precisa ser movida."
					+ " Faixa ocupada pelo pilar: de " + pilaresConflitantes.getFirst().inicioHorizontal()
					+ " m a " + pilaresConflitantes.getFirst().fimHorizontal() + " m.");
		}

		for (ElementoVao elemento : elementosVao) {
			String identificacao = (elemento.tipoElemento() == TipoElementoVao.VERGA
				? "Verga" : "Contraverga") + " da abertura " + elemento.indiceAbertura();
			if (!elemento.aplicavel()) {
				ressalvas.add(identificacao + " está fora da faixa controlada de vão até 1,50 m e exige definição específica.");
				continue;
			}
			if (!elemento.cabeNaParede())
				impedimentos.add(identificacao + " não cabe na parede com o traspasse adotado; afaste a abertura da borda ou aumente a parede.");
			boolean conflitaComApoio = distribuicao.pilares().stream().anyMatch(pilar ->
				sobrepoeHorizontalmente(
					elemento.inicioHorizontal().subtract(AFASTAMENTO_ELEMENTO_ATE_PILAR),
					elemento.fimHorizontal().add(AFASTAMENTO_ELEMENTO_ATE_PILAR),
					pilar.inicioHorizontal(), pilar.fimHorizontal()));
			boolean conflitaComJunta = distribuicao.paineis().stream().limit(Math.max(0, distribuicao.paineis().size() - 1L))
				.anyMatch(painel -> painel.fim().compareTo(elemento.inicioHorizontal()) > 0
					&& painel.fim().compareTo(elemento.fimHorizontal()) < 0);
			if (conflitaComApoio || conflitaComJunta)
				impedimentos.add(identificacao + " não preserva os 5 cm até um apoio ou ocupa uma junta; mova a abertura ou revise a distribuição estrutural.");
			else atendidos.add(identificacao + " pré-dimensionada geometricamente sem conflito com os apoios propostos.");
			for (int indice = 0; indice < aberturas.size(); indice++) {
				Abertura abertura = aberturas.get(indice);
				if (indice + 1 == elemento.indiceAbertura() || !abertura.possuiPosicaoInformada()) continue;
				boolean sobrepoeHorizontalmente = elemento.inicioHorizontal().compareTo(abertura.fimHorizontal()) < 0
					&& elemento.fimHorizontal().compareTo(abertura.inicioHorizontal()) > 0;
				boolean sobrepoeVerticalmente = elemento.base().compareTo(abertura.topo()) < 0
					&& elemento.topo().compareTo(abertura.base()) > 0;
				if (sobrepoeHorizontalmente && sobrepoeVerticalmente) {
					impedimentos.add(identificacao + " atravessa a abertura " + (indice + 1)
						+ "; afaste os vãos para preservar o elemento local.");
					break;
				}
			}
		}

		for (int primeiro = 0; primeiro < elementosVao.size(); primeiro++) {
			ElementoVao a = elementosVao.get(primeiro);
			if (!a.aplicavel()) continue;
			for (int segundo = primeiro + 1; segundo < elementosVao.size(); segundo++) {
				ElementoVao b = elementosVao.get(segundo);
				if (!b.aplicavel() || a.indiceAbertura() == b.indiceAbertura()) continue;
				boolean sobrepoeHorizontalmente = a.inicioHorizontal().compareTo(b.fimHorizontal()) < 0
					&& a.fimHorizontal().compareTo(b.inicioHorizontal()) > 0;
				boolean sobrepoeVerticalmente = a.base().compareTo(b.topo()) < 0 && a.topo().compareTo(b.base()) > 0;
				if (sobrepoeHorizontalmente && sobrepoeVerticalmente)
					ressalvas.add("As zonas de " + a.tipoElemento().name().toLowerCase() + " da abertura " + a.indiceAbertura()
						+ " e " + b.tipoElemento().name().toLowerCase() + " da abertura " + b.indiceAbertura()
						+ " se sobrepõem; afaste os vãos ou detalhe uma solução conjunta.");
			}
		}

		for (ResultadoRegraTecnica regra : regras) {
			// Uma verificação ainda indisponível não torna a geometria informada incoerente.
			if ("RESISTENCIA_PAREDE_001".equals(regra.codigoRegra())) continue;
			if (regra.nivel() == NivelResultadoRegra.ALERTA || regra.nivel() == NivelResultadoRegra.ENTRADA_INVALIDA)
				impedimentos.add(regra.nome() + ": " + regra.mensagem());
			else if (regra.nivel() == NivelResultadoRegra.ATENCAO)
				ressalvas.add(regra.nome() + ": " + regra.mensagem());
			else if (!regra.aplicavel())
				impedimentos.add(regra.nome() + ": " + regra.mensagem());
			else atendidos.add(regra.nome() + " calculada.");
		}

		for (var painel : distribuicao.paineis()) {
			var viga = painel.resultadoViga();
			if (viga == null) continue;
			var resistenciaViga = viga.resistenciaFlexao();
			if (resistenciaViga != null && "CALCULADO_COMPARAVEL".equals(resistenciaViga.estado())
				&& resistenciaViga.cargaSolicitanteEquivalenteKN() != null
				&& resistenciaViga.limiteCargaEquivalenteKN() != null
				&& resistenciaViga.cargaSolicitanteEquivalenteKN()
					.compareTo(resistenciaViga.limiteCargaEquivalenteKN()) > 0)
				impedimentos.add(formatarFalhaResistente("Viga do painel " + painel.indice(),
					resistenciaViga.cargaSolicitanteEquivalenteKN(), resistenciaViga.limiteCargaEquivalenteKN()));
			adicionarFalhaLimite(impedimentos, "Laje do painel " + painel.indice(), viga.limiteCargaLaje());
		}
		for (var pilar : distribuicao.pilares()) {
			if (pilar.resultadoPilar() != null)
				adicionarFalhaLimite(impedimentos, "Pilar " + pilar.indice(), pilar.resultadoPilar().limiteCarga());
		}
		for (ElementoVao elemento : elementosVao) {
			// O vão livre da contraverga é apenas uma envoltória de referência;
			// não classifica a casa apoiada continuamente sob a janela.
			if (elemento.tipoElemento() == TipoElementoVao.VERGA && elemento.solicitacao() != null)
				adicionarFalhaLimite(impedimentos,
					(elemento.tipoElemento() == TipoElementoVao.VERGA ? "Verga" : "Contraverga")
						+ " da abertura " + elemento.indiceAbertura(), elemento.solicitacao().limiteCarga());
		}

		if (!estimativa.aplicavel()) impedimentos.add("A estimativa de materiais não é aplicável à configuração informada.");
		else if (estimativa.aviso() != null && !estimativa.aviso().isBlank()) ressalvas.add(estimativa.aviso());
		else atendidos.add("Estimativa de materiais aplicável.");
		if (vedacaoMadeira) {
			atendidos.add("Tábuas, mata-juntas e peso próprio da vedação de madeira calculados por painel.");
			ressalvas.add("A seção de 6 × 1,2 cm das mata-juntas é provisória para a Casa de Araucária; confirme a peça antes de usar o quantitativo para compra.");
		}

		if (!vigaSolicitada) ressalvas.add("A análise não inclui vigas e pilares pré-dimensionados.");
		else if (distribuicao.paineis().stream().anyMatch(painel -> painel.resultadoViga() == null))
			impedimentos.add("Nem todos os painéis possuem uma viga calculada.");
		else atendidos.add("Todas as vigas possuem cargas, esforços e reações calculados.");

		if (vigaSolicitada && !pilarSolicitado)
			ressalvas.add("A viga foi calculada como um único trecho preliminar, mas não possui pilares configurados para materializar seus apoios.");
		if (pilarSolicitado) {
			if (distribuicao.pilares().stream().anyMatch(pilar -> pilar.resultadoPilar() == null))
				impedimentos.add("Nem todos os pilares propostos possuem seção preliminar calculada.");
			else {
				atendidos.add("Todos os pilares recebem as reações correspondentes e possuem seção preliminar.");
				if (distribuicao.pilares().stream().map(pilar -> pilar.resultadoPilar().menorDimensao())
					.anyMatch(dimensao -> dimensao.compareTo(new BigDecimal("0.19")) < 0))
					ressalvas.add("Há pilares na faixa dimensional excepcional de 14 cm a 18 cm.");
			}
		}

		var avisosViga = distribuicao.paineis().stream().map(painel -> painel.resultadoViga())
			.filter(Objects::nonNull).map(viga -> viga.avisoCargaLaje()).filter(Objects::nonNull).distinct().toList();
		ressalvas.addAll(avisosViga);

		boolean falhaResistente = impedimentos.stream().anyMatch(impedimento -> impedimento.contains("não atende:"));
		EstadoAvaliacao estado = !impedimentos.isEmpty() ? EstadoAvaliacao.CONFIGURACAO_INADEQUADA
			: !ressalvas.isEmpty() ? EstadoAvaliacao.CONFIGURACAO_COM_RESSALVAS : EstadoAvaliacao.CONFIGURACAO_COERENTE;
		String titulo = switch (estado) {
			case CONFIGURACAO_INADEQUADA -> falhaResistente ? "Verificação com erros" : "Configuração inadequada";
			case CONFIGURACAO_COM_RESSALVAS -> "Configuração com ressalvas";
			case CONFIGURACAO_COERENTE -> "Configuração coerente";
		};
		String resumo = switch (estado) {
			case CONFIGURACAO_INADEQUADA -> falhaResistente
				? "A solicitação supera o limite resistente de um ou mais elementos. Isso não representa aprovação estrutural."
				: "Existem impedimentos que precisam ser corrigidos.";
			case CONFIGURACAO_COM_RESSALVAS -> "A análise foi concluída, mas existem pontos que merecem atenção.";
			case CONFIGURACAO_COERENTE -> "Nenhum impedimento foi encontrado pelos critérios implementados e aplicáveis a este cenário. Isso não representa aprovação estrutural.";
		};
		return new AvaliacaoConfiguracao(estado, titulo, resumo, List.copyOf(impedimentos), List.copyOf(ressalvas), List.copyOf(atendidos));
	}

	private boolean sobrepoeHorizontalmente(BigDecimal inicioA, BigDecimal fimA, BigDecimal inicioB, BigDecimal fimB) {
		return inicioA.compareTo(fimB) < 0 && fimA.compareTo(inicioB) > 0;
	}

	private void adicionarFalhaLimite(List<String> impedimentos, String elemento,
		io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga limite) {
		if (limite != null && "CALCULADO_COMPARAVEL".equals(limite.estado())
			&& limite.cargaSolicitanteKN() != null && limite.limiteResistenteKN() != null
			&& limite.cargaSolicitanteKN().compareTo(limite.limiteResistenteKN()) > 0)
			impedimentos.add(formatarFalhaResistente(elemento, limite.cargaSolicitanteKN(), limite.limiteResistenteKN()));
	}

	private String formatarFalhaResistente(String elemento, BigDecimal solicitacao, BigDecimal limite) {
		var formato = new DecimalFormat("0.00", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-BR")));
		return elemento + " não atende: solicitação " + formato.format(solicitacao)
			+ " kN > limite resistente " + formato.format(limite) + " kN.";
	}
}
