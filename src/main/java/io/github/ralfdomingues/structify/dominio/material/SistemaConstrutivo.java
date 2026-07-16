package io.github.ralfdomingues.structify.dominio.material;

public enum SistemaConstrutivo {
	ALVENARIA("Alvenaria"),
	TABUA_E_MATA_JUNTA("Madeira — tábua e mata-junta");

	private final String nome;

	SistemaConstrutivo(String nome) {
		this.nome = nome;
	}

	public String nome() {
		return nome;
	}
}
