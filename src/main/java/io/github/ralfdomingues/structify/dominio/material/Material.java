package io.github.ralfdomingues.structify.dominio.material;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public enum Material {

	BLOCO_CERAMICO(
		"BLOCO_CERAMICO",
		"Bloco cerâmico",
		"m³",
		new BigDecimal("10.00")
	),
	BLOCO_CONCRETO(
		"BLOCO_CONCRETO",
		"Bloco de concreto",
		"m³",
		new BigDecimal("8.00")
	);

	private final String codigo;
	private final String nome;
	private final String unidadeEstimativa;
	private final BigDecimal percentualPerda;

	Material(
		String codigo,
		String nome,
		String unidadeEstimativa,
		BigDecimal percentualPerda
	) {
		this.codigo = codigo;
		this.nome = nome;
		this.unidadeEstimativa = unidadeEstimativa;
		this.percentualPerda = percentualPerda;
	}

	public static List<Material> listarDisponiveis() {
		return Arrays.asList(values());
	}

	public static Optional<Material> buscarPorCodigo(String codigo) {
		return listarDisponiveis()
			.stream()
			.filter(material -> material.codigo.equals(codigo))
			.findFirst();
	}

	public String codigo() {
		return codigo;
	}

	public String nome() {
		return nome;
	}

	public String unidadeEstimativa() {
		return unidadeEstimativa;
	}

	public BigDecimal percentualPerda() {
		return percentualPerda;
	}
}
