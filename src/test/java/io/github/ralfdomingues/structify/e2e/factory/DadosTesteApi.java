package io.github.ralfdomingues.structify.e2e.factory;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;

public final class DadosTesteApi {
	private DadosTesteApi() {}

	public static Map<String, Object> nome(String nome) { return Map.of("nome", nome); }

	public static Map<String, Object> snapshot(double comprimento) {
		return snapshot(comprimento, null);
	}

	public static Map<String, Object> snapshot(double comprimento, UUID versaoBaseId) {
		Map<String, Object> requisicao = new HashMap<>();
		requisicao.put("versaoBaseId", versaoBaseId);
		requisicao.put("snapshot", Map.of(
			"schemaVersion", 1,
			"valores", Map.of("comprimento", comprimento, "altura", 3, "codigoMaterial", "BLOCO_CERAMICO"),
			"aberturas", List.of()
		));
		return requisicao;
	}

	public static Map<String, Object> parede() {
		return Map.of("comprimento", 4, "altura", 3, "espessura", 0.15,
			"codigoMaterial", "BLOCO_CERAMICO", "aberturas", List.of());
	}
}
