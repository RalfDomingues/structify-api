package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Calcula ações características e resistência preliminar à flexão da seção de uma viga de madeira. */
public class CalculadoraVigaMadeira {
	private static final int ESCALA = 10;
	private final CalculadoraResistenciaFlexaoMadeira calculadoraResistencia = new CalculadoraResistenciaFlexaoMadeira();

	public Resultado calcular(Entrada entrada) {
		if (entrada == null) throw new IllegalArgumentException("Entrada da viga de madeira e obrigatoria");
		validarPositivo(entrada.vao(), "Vao");
		validarPositivo(entrada.largura(), "Largura");
		validarPositivo(entrada.altura(), "Altura");
		validarPositivo(entrada.pesoEspecifico(), "Peso especifico");
		validarPositivo(entrada.vaoAcoes(), "Vao das acoes");
		if (entrada.cargasRecebidas() == null) throw new IllegalArgumentException("Cargas recebidas sao obrigatorias");

		BigDecimal cargaPesoProprio = entrada.largura().multiply(entrada.altura()).multiply(entrada.pesoEspecifico());
		BigDecimal cargaPermanente = BigDecimal.ZERO;
		BigDecimal cargaVariavel = BigDecimal.ZERO;
		boolean naturezaNaoClassificada = false;
		List<ParcelaCarga> parcelas = new ArrayList<>(entrada.cargasRecebidas());
		for (ParcelaCarga parcela : parcelas) {
			if (parcela == null || parcela.valorLinear() == null || parcela.valorLinear().signum() < 0) {
				throw new IllegalArgumentException("Cargas recebidas devem ser nao negativas");
			}
		}
		parcelas.add(new ParcelaCarga("PESO_PROPRIO", "Peso proprio da viga de madeira",
			cargaPesoProprio, "PERMANENTE", "q = largura x altura x peso especifico"));
		for (ParcelaCarga parcela : parcelas) {
			if ("PERMANENTE".equals(parcela.natureza())) cargaPermanente = cargaPermanente.add(parcela.valorLinear());
			else if ("VARIAVEL".equals(parcela.natureza())) cargaVariavel = cargaVariavel.add(parcela.valorLinear());
			else naturezaNaoClassificada = true;
		}

		BigDecimal cargaLinearTotal = parcelas.stream().map(ParcelaCarga::valorLinear)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal cargaTotal = cargaLinearTotal.multiply(entrada.vaoAcoes());
		BigDecimal reacao = cargaTotal.divide(BigDecimal.valueOf(2), ESCALA, RoundingMode.HALF_UP);
		BigDecimal reacaoPermanente = cargaPermanente.multiply(entrada.vaoAcoes())
			.divide(BigDecimal.valueOf(2), ESCALA, RoundingMode.HALF_UP);
		BigDecimal reacaoVariavel = cargaVariavel.multiply(entrada.vaoAcoes())
			.divide(BigDecimal.valueOf(2), ESCALA, RoundingMode.HALF_UP);
		BigDecimal fatorMomento = entrada.vao().pow(2).divide(BigDecimal.valueOf(8), ESCALA, RoundingMode.HALF_UP);
		BigDecimal momento = cargaLinearTotal.multiply(fatorMomento);
		BigDecimal momentoPermanente = cargaPermanente.multiply(fatorMomento);
		BigDecimal momentoVariavel = cargaVariavel.multiply(fatorMomento);
		var resistencia = naturezaNaoClassificada
			? new CalculadoraResistenciaFlexaoMadeira.Resultado("DADOS_INSUFICIENTES",
				"PERFIL_INTERNO_PROPOSTO_C14", null, null, null, null, null, false, null, null,
				"ABNT NBR 7190-1:2022, 6.3.4.",
				"A natureza de uma ou mais parcelas não separa ação permanente de variável; Md não pode ser formado.")
			: calculadoraResistencia.calcular(entrada.largura(), entrada.altura(), momentoPermanente,
				momentoVariavel, entrada.vao());

		return new Resultado(entrada.vao(), entrada.vaoAcoes(), entrada.largura(), entrada.altura(), cargaPesoProprio,
			List.copyOf(parcelas), cargaLinearTotal, cargaTotal, momento, reacao, reacao, reacao,
			momentoPermanente, momentoVariavel, reacaoPermanente, reacaoVariavel, resistencia, "NAO_VERIFICADO",
			"Modelo biapoiado com carga uniformemente distribuida: Mmax = qL2/8; VA = VB = qL/2. "
				+ "Para a secao, Md = 1.3 * MG,k + 1.4 * MQ,k quando as naturezas estao classificadas.",
			"Solicitações: modelo estático elementar em Melo (2013), p. 28–38. Resistência: ABNT NBR 7190-1:2022, 5.8.3–5.8.5 e 6.3.4; combinações: ABNT NBR 8681:2003, versão corrigida 2004, Tabela 5.",
			"Resistencia da secao para perfil hipotetico de projeto C14, classe de umidade 4 e longa duracao; nao caracteriza a madeira real. "
				+ "Nao verifica estabilidade lateral, flecha, cisalhamento, ligacoes ou entalhes.");
	}

	private static void validarPositivo(BigDecimal valor, String nome) {
		if (valor == null || valor.signum() <= 0) throw new IllegalArgumentException(nome + " deve ser positivo");
	}

	public record Entrada(BigDecimal vao, BigDecimal largura, BigDecimal altura,
		BigDecimal pesoEspecifico, List<ParcelaCarga> cargasRecebidas, BigDecimal vaoAcoes) {
		public Entrada(BigDecimal vao, BigDecimal largura, BigDecimal altura,
			BigDecimal pesoEspecifico, List<ParcelaCarga> cargasRecebidas) {
			this(vao, largura, altura, pesoEspecifico, cargasRecebidas, vao);
		}
	}

	public record ParcelaCarga(String codigo, String descricao, BigDecimal valorLinear,
		String natureza, String memoriaCalculo) { }

	public record Resultado(BigDecimal vao, BigDecimal vaoAcoes, BigDecimal largura, BigDecimal altura,
		BigDecimal cargaLinearPesoProprio, List<ParcelaCarga> parcelasCarga,
		BigDecimal cargaLinearTotal, BigDecimal cargaTotal, BigDecimal momentoFletorMaximo,
		BigDecimal cortanteMaximo, BigDecimal reacaoApoioA, BigDecimal reacaoApoioB,
		BigDecimal momentoPermanenteCaracteristico, BigDecimal momentoVariavelCaracteristico,
		BigDecimal reacaoPermanenteCaracteristica, BigDecimal reacaoVariavelCaracteristica,
		CalculadoraResistenciaFlexaoMadeira.Resultado resistenciaFlexao,
		String estadoVerificacaoEstrutural, String memoriaCalculo, String fonte, String limitacoes) { }
}
