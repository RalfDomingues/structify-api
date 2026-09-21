package io.github.ralfdomingues.structify.dominio.material;

public enum SistemaConstrutivo {
	ALVENARIA("Alvenaria"),
	TABUA_E_MATA_JUNTA("Casa de Araucária — tábuas verticais e mata-juntas nas duas faces");

	private final String nome;

	SistemaConstrutivo(String nome) {
		this.nome = nome;
	}

	public String nome() {
		return nome;
	}
}
