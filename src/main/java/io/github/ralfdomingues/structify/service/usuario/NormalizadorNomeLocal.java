package io.github.ralfdomingues.structify.service.usuario;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Aplica o trimming e o limite de caracteres dos nomes locais. */
public final class NormalizadorNomeLocal {
	private NormalizadorNomeLocal() { }

	public static String normalizar(String nome, int limite, String mensagemErro) {
		if (nome == null || nome.trim().isEmpty() || nome.trim().length() > limite) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensagemErro);
		}
		return nome.trim();
	}
}
