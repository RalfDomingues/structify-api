package io.github.ralfdomingues.structify.dominio.avaliacao;

import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.regratecnica.NivelResultadoRegra;
import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class AvaliadorConfiguracao {

	public AvaliacaoConfiguracao avaliar(EstimativaMaterial estimativa, List<ResultadoRegraTecnica> regras,
		ResultadoDistribuicaoEstrutural distribuicao, boolean vigaSolicitada, boolean pilarSolicitado) {
		List<String> impedimentos = new ArrayList<>();
		List<String> ressalvas = new ArrayList<>();
		List<String> atendidos = new ArrayList<>();

		atendidos.add("Geometria da parede e das aberturas calculada sem conflitos.");
		if (distribuicao.quantidadePaineis() > 1)
			atendidos.add("Parede dividida em " + distribuicao.quantidadePaineis() + " painéis dentro da faixa adotada.");
		else atendidos.add("Comprimento compatível com um único painel no modelo adotado.");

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

		if (vigaSolicitada && !pilarSolicitado) ressalvas.add("Os pilares foram posicionados, mas ainda não foram pré-dimensionados.");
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
