package io.github.ralfdomingues.structify.e2e.cenarios;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.ralfdomingues.structify.e2e.constantes.RotasApi;
import io.github.ralfdomingues.structify.e2e.suporte.SuporteApiE2E;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class PilaresCompartilhadosE2E extends SuporteApiE2E {
	@Test
	void predimensionaPilarComAcoesDeVigaELajePorHttp() {
		Map<String, Object> entrada = Map.of("alturaLivre", 2.8, "fck", 25, "posicao", "INTERMEDIARIO",
			"acoes", List.of(
				Map.of("codigo", "PESO_PROPRIO_VIGA", "descricao", "Peso da viga", "valorCaracteristico", 2,
					"natureza", "PERMANENTE"),
				Map.of("codigo", "LAJE_SOBRECARGA", "descricao", "Sobrecarga da laje", "valorCaracteristico", 10,
					"natureza", "VARIAVEL")));

		ResponseEntity<JsonNode> resposta = api.criar(RotasApi.PILARES_COMPARTILHADOS, entrada);

		assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(resposta.getBody().path("codigoRegra").asText()).isEqualTo("PILAR-GEO-001");
		assertThat(resposta.getBody().path("parcelasSolicitacao").size()).isEqualTo(3);
		assertThat(resposta.getBody().path("parcelasSolicitacao").get(0).path("coeficientePonderacao").asDouble())
			.isEqualTo(1.35);
		assertThat(resposta.getBody().path("parcelasSolicitacao").get(1).path("coeficientePonderacao").asDouble())
			.isEqualTo(1.5);
		assertThat(resposta.getBody().path("solicitacaoTotalDeCalculo").asDouble()).isCloseTo(21.11145,
			org.assertj.core.data.Offset.offset(0.000001));
	}

	@Test
	void rejeitaAcoesAusentesValoresNegativosEPosicaoDesconhecidaPorHttp() {
		assertThat(api.criar(RotasApi.PILARES_COMPARTILHADOS,
			Map.of("alturaLivre", 2.8, "fck", 25, "posicao", "CANTO", "acoes", List.of()))
			.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		ResponseEntity<JsonNode> valorNegativo = api.criar(RotasApi.PILARES_COMPARTILHADOS,
			Map.of("alturaLivre", 2.8, "fck", 25, "posicao", "CANTO", "acoes", List.of(Map.of(
				"codigo", "LAJE_SOBRECARGA", "descricao", "Sobrecarga", "valorCaracteristico", -1,
				"natureza", "VARIAVEL"))));
		assertThat(valorNegativo.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		ResponseEntity<JsonNode> posicaoDesconhecida = api.criar(RotasApi.PILARES_COMPARTILHADOS,
			Map.of("alturaLivre", 2.8, "fck", 25, "posicao", "CENTRO", "acoes", List.of(Map.of(
				"codigo", "LAJE_SOBRECARGA", "descricao", "Sobrecarga", "valorCaracteristico", 1,
				"natureza", "VARIAVEL"))));
		assertThat(posicaoDesconhecida.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
	}
}
