package io.github.ralfdomingues.structify.dominio.avaliacao;

import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria;
import io.github.ralfdomingues.structify.dominio.madeira.CalculadoraResistenciaFlexaoMadeira;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Avalia as ressalvas explícitas da configuração geométrica simplificada da Casa de Araucária. */
public final class AvaliadorCasaAraucaria {
	public AvaliacaoConfiguracao avaliar(BigDecimal comprimento, EstimativaMaterial estimativa,
		ResultadoCasaAraucaria casa) {
		var impedimentos = new ArrayList<String>();
		var ressalvas = new ArrayList<String>();
		ressalvas.add("A carga da vedação de tábuas é calculada, mas a capacidade resistente da parede não é formada sem um modelo de ligações e restrições laterais; as peças do caminho de cargas são verificadas separadamente.");
		ressalvas.add("A carga da vedação de tábuas é calculada, mas a capacidade resistente da parede não é formada sem um modelo de ligações e restrições laterais; as peças do caminho de cargas são verificadas separadamente.");
		if (casa.paineis().size() == 1 && comprimento.compareTo(new BigDecimal("7")) > 0)
			ressalvas.add("O vão único supera a faixa geométrica preliminar de 7 m; considere esteios intermediários e avaliação estrutural profissional.");
		if (casa.pisoSuperior() != null && casa.pisoSuperior().sobrecargaUsoPorArea().signum() == 0)
			ressalvas.add("Nenhuma sobrecarga de uso foi atribuída ao piso superior; selecione um uso antes de interpretar as reações como cenário de ocupação.");
		if (estimativa.aviso() != null && !estimativa.aviso().isBlank()) ressalvas.add(estimativa.aviso());
		for (int indice = 0; indice < casa.solicitacoes().baldrames().size(); indice++)
			adicionarFalhaFlexao(impedimentos, "Baldrame", indice,
				casa.solicitacoes().baldrames().get(indice).resistenciaFlexao());
		for (int indice = 0; indice < casa.solicitacoes().frechais().size(); indice++)
			adicionarFalhaFlexao(impedimentos, "Frechal", indice,
				casa.solicitacoes().frechais().get(indice).resistenciaFlexao());
		for (int indice = 0; indice < casa.solicitacoes().limitesCargaPilares().size(); indice++) {
			var limite = casa.solicitacoes().limitesCargaPilares().get(indice);
			if ("CALCULADO_COMPARAVEL".equals(limite.estado()) && !limite.capacidadeSuficiente())
				impedimentos.add(formatarFalha("Esteio " + (indice + 1), limite.cargaSolicitanteKN(), limite.limiteResistenteKN()));
		}
		if (casa.pisoSuperior() != null) casa.pisoSuperior().barrotes().forEach(barrote ->
			adicionarFalhaFlexao(impedimentos, "Barrote", barrote.indice() - 1,
				barrote.solicitacao().resistenciaFlexao()));
		boolean coerente = ressalvas.isEmpty();
		boolean semErrosResistentes = impedimentos.isEmpty();
		return new AvaliacaoConfiguracao(
			!semErrosResistentes ? EstadoAvaliacao.CONFIGURACAO_INADEQUADA
				: coerente ? EstadoAvaliacao.CONFIGURACAO_COERENTE : EstadoAvaliacao.CONFIGURACAO_COM_RESSALVAS,
			!semErrosResistentes ? "Verificação com erros" : coerente ? "Configuração coerente" : "Configuração com ressalvas",
			!semErrosResistentes ? "Há elementos cuja solicitação supera o limite resistente calculado. Isso não representa aprovação estrutural."
				: coerente
					? "Nenhum impedimento foi encontrado pelos critérios implementados e aplicáveis a este cenário. Isso não representa aprovação estrutural."
					: "A análise foi concluída, mas há pontos de atenção nos critérios mapeados.",
			List.copyOf(impedimentos), List.copyOf(ressalvas), List.of(
				"Vedação, baldrames, frechais e pilares de madeira possuem inventários separados.",
				"Reações das vigas foram transmitidas aos pilares correspondentes.",
				"Hipóteses geométricas e limites de verificação permanecem registrados nas memórias dos elementos."));
	}

	private void adicionarFalhaFlexao(List<String> impedimentos, String nome, int indice,
		CalculadoraResistenciaFlexaoMadeira.Resultado resistencia) {
		if (resistencia != null && "CALCULADO_COMPARAVEL".equals(resistencia.estado()) && !resistencia.secaoAtende())
			impedimentos.add(formatarFalha(nome + " " + (indice + 1),
				resistencia.cargaSolicitanteEquivalenteKN(), resistencia.limiteCargaEquivalenteKN()));
	}

	private String formatarFalha(String elemento, BigDecimal solicitacao, BigDecimal limite) {
		return elemento + " não atende: solicitação " + formatarKN(solicitacao)
			+ " kN > limite resistente " + formatarKN(limite) + " kN.";
	}

	private String formatarKN(BigDecimal valor) {
		var formato = new DecimalFormat("0.00", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-BR")));
		return formato.format(valor);
	}
}
