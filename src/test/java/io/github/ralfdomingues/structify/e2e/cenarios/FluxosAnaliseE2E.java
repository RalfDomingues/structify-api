package io.github.ralfdomingues.structify.e2e.cenarios;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.ralfdomingues.structify.e2e.constantes.RotasApi;
import io.github.ralfdomingues.structify.e2e.factory.DadosTesteApi;
import io.github.ralfdomingues.structify.e2e.suporte.SuporteApiE2E;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class FluxosAnaliseE2E extends SuporteApiE2E {
	@Test
	void calculaParedeCompletaPorHttp() {
		ResponseEntity<JsonNode> resposta = api.criar(RotasApi.ANALISES, DadosTesteApi.parede());
		assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(resposta.getBody().path("areaBruta").asDouble()).isEqualTo(12);
		assertThat(resposta.getBody().path("areaLiquida").asDouble()).isEqualTo(12);
		assertThat(resposta.getBody().path("volume").asDouble()).isEqualTo(1.8);
	}

	@Test
	void rejeitaDimensaoEMaterialInvalidosPorHttp() {
		assertThat(api.criar(RotasApi.ANALISES, Map.of("comprimento", 0, "altura", 3,
			"espessura", 0.15, "codigoMaterial", "BLOCO_CERAMICO"))
			.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(api.criar(RotasApi.ANALISES, Map.of("comprimento", 4, "altura", 3,
			"espessura", 0.15, "codigoMaterial", "INEXISTENTE"))
			.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
	}
}
