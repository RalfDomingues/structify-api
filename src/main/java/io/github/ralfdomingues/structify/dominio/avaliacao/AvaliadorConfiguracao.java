package io.github.ralfdomingues.structify.dominio.avaliacao;

import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.regratecnica.NivelResultadoRegra;
import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class AvaliadorConfiguracao {
	public AvaliacaoConfiguracao avaliar(EstimativaMaterial estimativa, List<ResultadoRegraTecnica> regras,
		ResultadoDistribuicaoEstrutural distribuicao, boolean vigaSolicitada, boolean pilarSolicitado) {
		return avaliar(estimativa, regras, distribuicao, List.of(), vigaSolicitada, pilarSolicitado);
	}

	public AvaliacaoConfiguracao avaliar(EstimativaMaterial estimativa, List<ResultadoRegraTecnica> regras,
		ResultadoDistribuicaoEstrutural distribuicao, List<Abertura> aberturas, boolean vigaSolicitada, boolean pilarSolicitado) {
		List<String> impedimentos = new ArrayList<>();
		List<String> ressalvas = new ArrayList<>();
		List<String> atendidos = new ArrayList<>();

		atendidos.add("Geometria da parede e das aberturas calculada sem conflitos.");
		if (distribuicao.quantidadePaineis() > 1)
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
				.filter(pilar -> pilar.posicaoLongitudinal().compareTo(abertura.inicioHorizontal()) > 0
					&& pilar.posicaoLongitudinal().compareTo(abertura.fimHorizontal()) < 0).toList();
			if (!pilaresConflitantes.isEmpty())
				impedimentos.add(identificacao + " está onde passará um pilar e precisa ser movida."
					+ " Posição do pilar: " + pilaresConflitantes.getFirst().posicaoLongitudinal() + " m.");
		}

		for (ResultadoRegraTecnica regra : regras) {
			if (!regra.aplicavel() || regra.nivel() == NivelResultadoRegra.ALERTA || regra.nivel() == NivelResultadoRegra.ENTRADA_INVALIDA)
				impedimentos.add(regra.nome() + ": " + regra.mensagem());
			else if (regra.nivel() == NivelResultadoRegra.ATENCAO)
				ressalvas.add(regra.nome() + ": " + regra.mensagem());
			else atendidos.add(regra.nome() + " calculada.");
		}

		if (!estimativa.aplicavel()) impedimentos.add("A estimativa de materiais não é aplicável à configuração informada.");
		else if (estimativa.aviso() != null && !estimativa.aviso().isBlank()) ressalvas.add(estimativa.aviso());
		else atendidos.add("Estimativa de materiais aplicável.");

		if (!vigaSolicitada) ressalvas.add("A análise não inclui vigas e pilares pré-dimensionados.");
		else if (distribuicao.paineis().stream().anyMatch(painel -> painel.resultadoViga() == null))
			impedimentos.add("Nem todos os painéis possuem uma viga calculada.");
		else atendidos.add("Todas as vigas possuem cargas, esforços e reações calculados.");

		if (vigaSolicitada && !pilarSolicitado)
			ressalvas.add("A análise calcula as vigas e suas reações, mas termina nos apoios porque nenhum pilar foi configurado.");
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
			.filter(java.util.Objects::nonNull).map(viga -> viga.avisoCargaLaje()).filter(java.util.Objects::nonNull).distinct().toList();
		ressalvas.addAll(avisosViga);

		EstadoAvaliacao estado = !impedimentos.isEmpty() ? EstadoAvaliacao.CONFIGURACAO_INADEQUADA
			: !ressalvas.isEmpty() ? EstadoAvaliacao.CONFIGURACAO_COM_RESSALVAS : EstadoAvaliacao.CONFIGURACAO_COERENTE;
		String titulo = switch (estado) {
			case CONFIGURACAO_INADEQUADA -> "Configuração inadequada";
			case CONFIGURACAO_COM_RESSALVAS -> "Configuração com ressalvas";
			case CONFIGURACAO_COERENTE -> "Configuração coerente";
		};
		String resumo = switch (estado) {
			case CONFIGURACAO_INADEQUADA -> "Existem impedimentos que precisam ser corrigidos.";
			case CONFIGURACAO_COM_RESSALVAS -> "A análise foi concluída, mas existem pontos que merecem atenção.";
			case CONFIGURACAO_COERENTE -> "Todos os critérios avaliados pelo Structify foram atendidos.";
		};
		return new AvaliacaoConfiguracao(estado, titulo, resumo, List.copyOf(impedimentos), List.copyOf(ressalvas), List.copyOf(atendidos));
	}
}
