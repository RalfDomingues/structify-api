package io.github.ralfdomingues.structify.service.cenario;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.github.ralfdomingues.structify.e2e.factory.DadosTesteApi;
import java.math.BigDecimal;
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

  @Test
  void rejeitaPrecisaoNumericaPatologicaEmSnapshot() {
    ObjectNode snapshot = base();
    ((ObjectNode) snapshot.path("valores")).put("comprimento", new BigDecimal("1E-999999999"));
    ResponseStatusException erro =
        assertThrows(ResponseStatusException.class, () -> validador.validar(snapshot));
    assertEquals(HttpStatus.BAD_REQUEST, erro.getStatusCode());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("snapshotsInvalidos")
  void rejeitaDadosIncompativeis(String caso, Consumer<ObjectNode> alterar) {
    ObjectNode snapshot = base();
    alterar.accept(snapshot);
    ResponseStatusException erro =
        assertThrows(ResponseStatusException.class, () -> validador.validar(snapshot));
    assertEquals(HttpStatus.BAD_REQUEST, erro.getStatusCode());
  }

  private ObjectNode base() {
    return mapper.valueToTree(DadosTesteApi.snapshot(4).get("snapshot"));
  }

  @Test
  void aceitaCasaComQuatroParedesEConfiguracoesIndividuais() {
    ObjectNode casa = baseCasa();
    ((ObjectNode) casa.path("paredes").get(1).path("valores")).put("comprimento", 6);
    ((ObjectNode) casa.path("paredes").get(3).path("valores")).put("comprimento", 6);
    ((ObjectNode) casa.path("paredes").get(2)).put("origemZ", 6);
    ((ObjectNode) casa.path("paredes").get(3)).put("origemZ", 6);
    assertDoesNotThrow(() -> validador.validar(casa));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("casasInvalidas")
  void rejeitaCasaIncompativel(String caso, Consumer<ObjectNode> alterar) {
    ObjectNode casa = baseCasa();
    alterar.accept(casa);
    assertEquals(
        HttpStatus.BAD_REQUEST,
        assertThrows(ResponseStatusException.class, () -> validador.validar(casa)).getStatusCode());
  }

  private ObjectNode baseCasa() {
    ObjectNode casa =
        mapper.createObjectNode().put("schemaVersion", 2).put("paredeAtivaId", "frente");
    ArrayNode paredes = casa.putArray("paredes");
    String[] ids = {"frente", "direita", "fundos", "esquerda"};
    for (int indice = 0; indice < 4; indice++) {
      ObjectNode parede =
          paredes
              .addObject()
              .put("id", ids[indice])
              .put("origemX", indice == 1 || indice == 2 ? 4 : 0)
              .put("origemZ", indice >= 2 ? 4 : 0)
              .put("orientacao", indice * 90);
      ObjectNode configuracao = base();
      parede.set("valores", configuracao.path("valores").deepCopy());
      parede.set("aberturas", configuracao.path("aberturas").deepCopy());
    }
    return casa;
  }

  @Test
  void aceitaParedeLivreComProfundidadeEPosicao() {
    assertDoesNotThrow(() -> validador.validar(baseParedesLivres()));
  }

  @Test
  void aceitaConfiguracaoIndependenteDaParedeLivre() {
    ObjectNode snapshot = baseParedesLivres();
    ObjectNode adicional = (ObjectNode) snapshot.path("paredesAdicionais").get(0);
    adicional.set("valores", snapshot.path("valores").deepCopy());
    adicional.set("aberturas", snapshot.path("aberturas").deepCopy());
    assertDoesNotThrow(() -> validador.validar(snapshot));
    ((ObjectNode) adicional.path("valores")).put("codigoMaterial", "INVALIDO");
    assertEquals(
        HttpStatus.BAD_REQUEST,
        assertThrows(ResponseStatusException.class, () -> validador.validar(snapshot))
            .getStatusCode());
  }

  @Test
  void rejeitaParedeLivreDiagonal() {
    ObjectNode snapshot = baseParedesLivres();
    ((ObjectNode) snapshot.path("paredesAdicionais").get(0)).put("fimZ", 1);
    assertEquals(
        HttpStatus.BAD_REQUEST,
        assertThrows(ResponseStatusException.class, () -> validador.validar(snapshot))
            .getStatusCode());
  }

  @Test
  void rejeitaSentidoQueEstouraInteiroMesmoQuandoTruncamentoSeriaUm() {
    ObjectNode snapshot = baseParedesLivres();
    ((ObjectNode) snapshot.path("paredesAdicionais").get(0)).put("sentido", 4_294_967_297L);

    assertEquals(
        HttpStatus.BAD_REQUEST,
        assertThrows(ResponseStatusException.class, () -> validador.validar(snapshot))
            .getStatusCode());
  }

  @Test
  void aceitaIdsLongosDistintosSemColisaoPorTruncamento() {
    ObjectNode snapshot = baseParedesLivres();
    ArrayNode paredes = (ArrayNode) snapshot.path("paredesAdicionais");
    ObjectNode segundaParede = ((ObjectNode) paredes.get(0)).deepCopy();
    segundaParede.put("id", 4_294_967_297L);
    paredes.add(segundaParede);

    assertDoesNotThrow(() -> validador.validar(snapshot));
  }

  @Test
  void aceitaLimitesGeometricosEQuantidadeMaximaDeParedesLivres() {
    ObjectNode snapshot = baseParedesLivres();
    ArrayNode paredes = (ArrayNode) snapshot.path("paredesAdicionais");
    ObjectNode parede = (ObjectNode) paredes.get(0);
    parede.put("fimX", 1.5);
    parede.put("fimZ", 0.000001);
    parede.put("altura", 0.000001);
    parede.put("espessura", 0.05);
    for (int id = 2; id <= 100; id++) {
      ObjectNode adicional = parede.deepCopy();
      adicional.put("id", id);
      paredes.add(adicional);
    }

    assertDoesNotThrow(() -> validador.validar(snapshot));
  }

  @Test
  void rejeitaGeometriasAbaixoDosLimitesETetoDeParedesExcedido() {
    assertParedeLivreInvalida(parede -> parede.put("fimX", 1.499999));
    assertParedeLivreInvalida(parede -> parede.put("altura", 0));
    assertParedeLivreInvalida(parede -> parede.put("espessura", 0.049999));
    assertParedeLivreInvalida(parede -> parede.put("fimZ", 0.0000011));

    ObjectNode snapshot = baseParedesLivres();
    ArrayNode paredes = (ArrayNode) snapshot.path("paredesAdicionais");
    ObjectNode modelo = (ObjectNode) paredes.get(0);
    for (int id = 2; id <= 101; id++) {
      ObjectNode adicional = modelo.deepCopy();
      adicional.put("id", id);
      paredes.add(adicional);
    }
    assertEquals(
        HttpStatus.BAD_REQUEST,
        assertThrows(ResponseStatusException.class, () -> validador.validar(snapshot))
            .getStatusCode());
  }

  private void assertParedeLivreInvalida(Consumer<ObjectNode> alterar) {
    ObjectNode snapshot = baseParedesLivres();
    alterar.accept((ObjectNode) snapshot.path("paredesAdicionais").get(0));
    assertEquals(
        HttpStatus.BAD_REQUEST,
        assertThrows(ResponseStatusException.class, () -> validador.validar(snapshot))
            .getStatusCode());
  }

  private ObjectNode baseParedesLivres() {
    ObjectNode snapshot = base();
    snapshot.put("schemaVersion", 3);
    snapshot
        .putArray("paredesAdicionais")
        .addObject()
        .put("id", 1)
        .put("eixo", "Z")
        .put("inicioX", 1)
        .put("inicioZ", 0)
        .put("fimX", 5)
        .put("fimZ", 0)
        .put("baseY", 0)
        .put("altura", 2.8)
        .put("espessura", 0.15)
        .put("sentido", 1);
    return snapshot;
  }

  private static Stream<Arguments> casasInvalidas() {
    return Stream.of(
        Arguments.of(
            "parede ausente",
            (Consumer<ObjectNode>) s -> ((ArrayNode) s.path("paredes")).remove(3)),
        Arguments.of(
            "id duplicado",
            (Consumer<ObjectNode>)
                s -> ((ObjectNode) s.path("paredes").get(1)).put("id", "frente")),
        Arguments.of(
            "parede ativa ausente", (Consumer<ObjectNode>) s -> s.put("paredeAtivaId", "outra")),
        Arguments.of(
            "orientacao invalida",
            (Consumer<ObjectNode>)
                s -> ((ObjectNode) s.path("paredes").get(2)).put("orientacao", 45)),
        Arguments.of(
            "coordenada excessiva",
            (Consumer<ObjectNode>)
                s -> ((ObjectNode) s.path("paredes").get(0)).put("origemX", 1_000_000_001)),
        Arguments.of(
            "material invalido",
            (Consumer<ObjectNode>)
                s ->
                    ((ObjectNode) s.path("paredes").get(3).path("valores"))
                        .put("codigoMaterial", "INVALIDO")),
        Arguments.of(
            "canto desconectado",
            (Consumer<ObjectNode>) s -> ((ObjectNode) s.path("paredes").get(2)).put("origemX", 5)),
        Arguments.of(
            "parede oposta diferente",
            (Consumer<ObjectNode>)
                s -> ((ObjectNode) s.path("paredes").get(3).path("valores")).put("comprimento", 5)),
        Arguments.of(
            "lado inesperado",
            (Consumer<ObjectNode>)
                s -> ((ObjectNode) s.path("paredes").get(3)).put("id", "quinta")));
  }

  private static Stream<Arguments> snapshotsInvalidos() {
    return Stream.of(
        Arguments.of("esquema futuro", (Consumer<ObjectNode>) s -> s.put("schemaVersion", 4)),
        Arguments.of(
            "esquema fracionario", (Consumer<ObjectNode>) s -> s.put("schemaVersion", 1.5)),
        Arguments.of(
            "esquema numerico fora de int",
            (Consumer<ObjectNode>) s -> s.put("schemaVersion", 4_294_967_297L)),
        Arguments.of("campo extra", (Consumer<ObjectNode>) s -> s.put("extra", true)),
        Arguments.of(
            "aberturas nao sao lista", (Consumer<ObjectNode>) s -> s.put("aberturas", "texto")),
        Arguments.of("valores ausentes", (Consumer<ObjectNode>) s -> s.remove("valores")),
        Arguments.of(
            "medida textual",
            (Consumer<ObjectNode>) s -> ((ObjectNode) s.path("valores")).put("comprimento", "4")),
        Arguments.of(
            "medida excessiva",
            (Consumer<ObjectNode>)
                s -> ((ObjectNode) s.path("valores")).put("altura", 1_000_000_001)),
        Arguments.of(
            "unidade desconhecida",
            (Consumer<ObjectNode>)
                s -> ((ObjectNode) s.path("valores")).put("unidadeAltura", "km")),
        Arguments.of(
            "material desconhecido",
            (Consumer<ObjectNode>)
                s -> ((ObjectNode) s.path("valores")).put("codigoMaterial", "INVALIDO")),
        Arguments.of(
            "campo da viga ausente",
            (Consumer<ObjectNode>)
                s -> ((ObjectNode) s.path("valores").path("viga")).remove("fck")),
        Arguments.of(
            "uso da laje invalido",
            (Consumer<ObjectNode>)
                s -> ((ObjectNode) s.path("valores").path("viga")).put("tipoUsoLaje", "INVALIDO")),
        Arguments.of(
            "natureza de carga invalida",
            (Consumer<ObjectNode>)
                s ->
                    ((ObjectNode) s.path("valores").path("viga"))
                        .put("naturezaCargaAdicional", "INVALIDA")),
        Arguments.of(
            "pilar com incluir textual",
            (Consumer<ObjectNode>)
                s -> ((ObjectNode) s.path("valores").path("pilar")).put("incluir", "false")),
        Arguments.of(
            "abertura sem tipo",
            (Consumer<ObjectNode>) s -> s.putArray("aberturas").addObject().put("largura", 1)),
        Arguments.of(
            "abertura com tipo invalido",
            (Consumer<ObjectNode>)
                s ->
                    s.putArray("aberturas")
                        .addObject()
                        .put("tipo", "VAO")
                        .put("largura", 1)
                        .put("unidadeLargura", "m")
                        .put("altura", 1)
                        .put("unidadeAltura", "m")
                        .put("centroHorizontal", 1)
                        .put("distanciaPiso", 0)
                        .put("unidadeDistanciaPiso", "m")));
  }
}
