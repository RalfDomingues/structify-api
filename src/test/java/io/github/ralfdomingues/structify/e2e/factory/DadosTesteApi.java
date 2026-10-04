package io.github.ralfdomingues.structify.e2e.factory;

import java.util.List;
import java.util.Map;

public final class DadosTesteApi {
	private DadosTesteApi() {}

	public static Map<String, Object> nome(String nome) { return Map.of("nome", nome); }

	public static Map<String, Object> snapshot(double comprimento) {
		return Map.of("snapshot", Map.of(
			"schemaVersion", 1,
			"valores", Map.of("comprimento", comprimento, "altura", 3, "codigoMaterial", "BLOCO_CERAMICO"),
			"aberturas", List.of()
		));
	}

	public static Map<String, Object> parede() {
		return Map.of("comprimento", 4, "altura", 3, "espessura", 0.15,
			"codigoMaterial", "BLOCO_CERAMICO", "aberturas", List.of());
	}
}
