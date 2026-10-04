package io.github.ralfdomingues.structify.service.cenario;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.github.ralfdomingues.structify.e2e.factory.DadosTesteApi;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class ValidadorSnapshotCenarioTest {
	private final ObjectMapper mapper = new ObjectMapper();
	private final ValidadorSnapshotCenario validador = new ValidadorSnapshotCenario();

	@Test
	void aceitaRascunhoIncompletoEConfiguracaoOpcional() {
		ObjectNode snapshot = base();
		ObjectNode valores = (ObjectNode) snapshot.path("valores");
		valores.putNull("comprimento");
		valores.put("codigoMaterial", "");
		((ObjectNode) valores.path("viga")).put("tipoUsoLaje", "RESIDENCIAL_GERAL");
		((ObjectNode) valores.path("viga")).put("naturezaCargaAdicional", "PERMANENTE");
		assertDoesNotThrow(() -> validador.validar(snapshot));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("snapshotsInvalidos")
	void rejeitaDadosIncompativeis(String caso, Consumer<ObjectNode> alterar) {
		ObjectNode snapshot = base();
		alterar.accept(snapshot);
		ResponseStatusException erro = assertThrows(ResponseStatusException.class,
			() -> validador.validar(snapshot));
		assertEquals(HttpStatus.BAD_REQUEST, erro.getStatusCode());
	}

	private ObjectNode base() {
		return mapper.valueToTree(DadosTesteApi.snapshot(4).get("snapshot"));
	}

	private static Stream<Arguments> snapshotsInvalidos() {
		return Stream.of(
			Arguments.of("esquema futuro", (Consumer<ObjectNode>) s -> s.put("schemaVersion", 2)),
			Arguments.of("esquema fracionario", (Consumer<ObjectNode>) s -> s.put("schemaVersion", 1.5)),
			Arguments.of("esquema numerico fora de int", (Consumer<ObjectNode>) s -> s.put("schemaVersion", 4_294_967_297L)),
			Arguments.of("campo extra", (Consumer<ObjectNode>) s -> s.put("extra", true)),
			Arguments.of("aberturas nao sao lista", (Consumer<ObjectNode>) s -> s.put("aberturas", "texto")),
			Arguments.of("valores ausentes", (Consumer<ObjectNode>) s -> s.remove("valores")),
			Arguments.of("medida textual", (Consumer<ObjectNode>) s -> ((ObjectNode) s.path("valores")).put("comprimento", "4")),
			Arguments.of("medida excessiva", (Consumer<ObjectNode>) s -> ((ObjectNode) s.path("valores")).put("altura", 1_000_000_001)),
			Arguments.of("unidade desconhecida", (Consumer<ObjectNode>) s -> ((ObjectNode) s.path("valores")).put("unidadeAltura", "km")),
			Arguments.of("material desconhecido", (Consumer<ObjectNode>) s -> ((ObjectNode) s.path("valores")).put("codigoMaterial", "INVALIDO")),
			Arguments.of("campo da viga ausente", (Consumer<ObjectNode>) s -> ((ObjectNode) s.path("valores").path("viga")).remove("fck")),
			Arguments.of("uso da laje invalido", (Consumer<ObjectNode>) s -> ((ObjectNode) s.path("valores").path("viga")).put("tipoUsoLaje", "INVALIDO")),
			Arguments.of("natureza de carga invalida", (Consumer<ObjectNode>) s -> ((ObjectNode) s.path("valores").path("viga")).put("naturezaCargaAdicional", "INVALIDA")),
			Arguments.of("pilar com incluir textual", (Consumer<ObjectNode>) s -> ((ObjectNode) s.path("valores").path("pilar")).put("incluir", "false")),
			Arguments.of("abertura sem tipo", (Consumer<ObjectNode>) s -> s.putArray("aberturas").addObject().put("largura", 1)),
			Arguments.of("abertura com tipo invalido", (Consumer<ObjectNode>) s -> s.putArray("aberturas").addObject()
				.put("tipo", "VAO").put("largura", 1).put("unidadeLargura", "m").put("altura", 1)
				.put("unidadeAltura", "m").put("centroHorizontal", 1).put("distanciaPiso", 0)
				.put("unidadeDistanciaPiso", "m"))
		);
	}
}
