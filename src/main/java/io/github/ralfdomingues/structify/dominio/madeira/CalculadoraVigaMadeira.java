package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Calcula apenas solicitacoes de uma viga de madeira biapoiada; nao verifica sua resistencia. */
public class CalculadoraVigaMadeira {
	private static final int ESCALA = 10;

	public Resultado calcular(Entrada entrada) {
		if (entrada == null) throw new IllegalArgumentException("Entrada da viga de madeira e obrigatoria");
		validarPositivo(entrada.vao(), "Vao");
		validarPositivo(entrada.largura(), "Largura");
		validarPositivo(entrada.altura(), "Altura");
		validarPositivo(entrada.pesoEspecifico(), "Peso especifico");
		if (entrada.cargasRecebidas() == null) throw new IllegalArgumentException("Cargas recebidas sao obrigatorias");

		BigDecimal cargaPesoProprio = entrada.largura().multiply(entrada.altura())
			.multiply(entrada.pesoEspecifico());
		List<ParcelaCarga> parcelas = new ArrayList<>(entrada.cargasRecebidas());
		parcelas.forEach(parcela -> {
			if (parcela == null || parcela.valorLinear() == null || parcela.valorLinear().signum() < 0) {
				throw new IllegalArgumentException("Cargas recebidas devem ser nao negativas");
			}
		});
		parcelas.add(new ParcelaCarga("PESO_PROPRIO", "Peso proprio da viga de madeira",
			cargaPesoProprio, "PERMANENTE",
			"q = largura x altura x peso especifico"));

		BigDecimal cargaLinearTotal = parcelas.stream().map(ParcelaCarga::valorLinear)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal cargaTotal = cargaLinearTotal.multiply(entrada.vao());
		BigDecimal reacao = cargaTotal.divide(BigDecimal.valueOf(2), ESCALA, RoundingMode.HALF_UP);
		BigDecimal momento = cargaLinearTotal.multiply(entrada.vao().pow(2))
			.divide(BigDecimal.valueOf(8), ESCALA, RoundingMode.HALF_UP);

		return new Resultado(entrada.vao(), entrada.largura(), entrada.altura(), cargaPesoProprio,
			List.copyOf(parcelas), cargaLinearTotal, cargaTotal, momento, reacao, reacao, reacao,
			"NAO_VERIFICADO",
			"Modelo biapoiado com carga uniformemente distribuida: Mmax = qL2/8; VA = VB = qL/2.",
			"Modelo estatico elementar registrado em Melo (2013), p. 28-38; peso especifico e secao informados como parametros rastreaveis.",
			"Nao verifica resistencia, deformacao, estabilidade lateral, ligacoes, entalhes, umidade ou combinacoes normativas.");
	}

	private static void validarPositivo(BigDecimal valor, String nome) {
		if (valor == null || valor.signum() <= 0) throw new IllegalArgumentException(nome + " deve ser positivo");
	}

	public record Entrada(BigDecimal vao, BigDecimal largura, BigDecimal altura,
		BigDecimal pesoEspecifico, List<ParcelaCarga> cargasRecebidas) { }

	public record ParcelaCarga(String codigo, String descricao, BigDecimal valorLinear,
		String natureza, String memoriaCalculo) { }

	public record Resultado(BigDecimal vao, BigDecimal largura, BigDecimal altura,
		BigDecimal cargaLinearPesoProprio, List<ParcelaCarga> parcelasCarga,
		BigDecimal cargaLinearTotal, BigDecimal cargaTotal, BigDecimal momentoFletorMaximo,
		BigDecimal cortanteMaximo, BigDecimal reacaoApoioA, BigDecimal reacaoApoioB,
		String estadoVerificacaoEstrutural,
		String memoriaCalculo, String fonte, String limitacoes) { }
}
