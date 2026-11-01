package io.github.ralfdomingues.structify.e2e.cenarios;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.ralfdomingues.structify.e2e.constantes.RotasApi;
import io.github.ralfdomingues.structify.e2e.factory.DadosTesteApi;
import io.github.ralfdomingues.structify.e2e.suporte.SuporteApiE2E;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class EscalaProjetosE2E extends SuporteApiE2E {
  @ParameterizedTest(name = "analisa parede {0} de {1} x {2} m com espessura canônica {4} m")
  @MethodSource("escalasDeParedes")
  void analisaAlvenariaEMadeiraEmEscalasPequenasEGrandes(
      String material,
      double comprimento,
      double altura,
      double espessura,
      double espessuraCanonica) {
    Map<String, Object> entrada =
        Map.of(
            "comprimento",
            comprimento,
            "altura",
            altura,
            "espessura",
            espessura,
            "codigoMaterial",
            material,
            "aberturas",
            List.of());

    ResponseEntity<JsonNode> resposta = api.criar(RotasApi.ANALISES, entrada);

    assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
    JsonNode analise = resposta.getBody();
    double areaEsperada = comprimento * altura;
    assertThat(analise.path("areaBruta").decimalValue())
        .isEqualByComparingTo(BigDecimal.valueOf(areaEsperada));
    assertThat(analise.path("areaLiquida").decimalValue())
        .isEqualByComparingTo(BigDecimal.valueOf(areaEsperada));
    BigDecimal volumeEsperado =
        BigDecimal.valueOf(comprimento)
            .multiply(BigDecimal.valueOf(altura))
            .multiply(BigDecimal.valueOf(espessuraCanonica));
    assertThat(analise.path("volume").decimalValue()).isEqualByComparingTo(volumeEsperado);
    assertThat(analise.path("volume").asDouble()).isFinite();
  }

  static List<Arguments> escalasDeParedes() {
    return List.of(
        Arguments.of("BLOCO_CERAMICO", 0.6, 2.4, 0.09, 0.09),
        Arguments.of("TABUA_E_MATA_JUNTA", 0.6, 2.4, 0.10, 0.10),
        Arguments.of("BLOCO_CERAMICO", 500.0, 6.0, 0.15, 0.14),
        Arguments.of("TABUA_E_MATA_JUNTA", 500.0, 6.0, 0.10, 0.10));
  }

  @Test
  void salvaCasaPequenaDeAlvenariaSemParedesInternas() {
    UUID perfil = criarPerfil();
    UUID projeto = criarProjeto(perfil, "Casa compacta de alvenaria");
    Map<String, Object> snapshot = casaRetangular(0.6, 0.8, 2.4, "BLOCO_CERAMICO");

    JsonNode salva = salvar(perfil, projeto, snapshot);

    assertThat(salva.path("paredes")).hasSize(4);
    assertThat(salva.path("paredes").findValuesAsText("codigoMaterial"))
        .containsOnly("BLOCO_CERAMICO");
  }

  @Test
  void salvaCasaAmplaDeMadeiraSemParedesInternas() {
    UUID perfil = criarPerfil();
    UUID projeto = criarProjeto(perfil, "Casa ampla de madeira");
    Map<String, Object> snapshot = casaRetangular(500, 300, 6, "TABUA_E_MATA_JUNTA");

    JsonNode salva = salvar(perfil, projeto, snapshot);

    assertThat(salva.path("paredes")).hasSize(4);
    assertThat(salva.path("paredes").findValuesAsText("codigoMaterial"))
        .containsOnly("TABUA_E_MATA_JUNTA");
    assertThat(salva.path("paredes").get(0).path("valores").path("comprimento").asDouble())
        .isEqualTo(500);
  }

  @Test
  void salvaCasaDeMadeiraComParedesInternasDeTamanhosDiferentes() {
    UUID perfil = criarPerfil();
    UUID projeto = criarProjeto(perfil, "Casa de madeira com divisórias");
    Map<String, Object> snapshot =
        projetoComParedesInternas(1.2, 1.5, 2.2, "TABUA_E_MATA_JUNTA", 3);

    JsonNode salva = salvar(perfil, projeto, snapshot);

    assertThat(salva.path("paredesAdicionais")).hasSize(3);
    assertThat(salva.path("paredesAdicionais").get(0).path("fimX").asDouble())
        .isNotEqualTo(salva.path("paredesAdicionais").get(1).path("fimX").asDouble());
  }

  @Test
  void salvaMansaoDeAlvenariaNoLimiteDeCemParedesInternas() {
    UUID perfil = criarPerfil();
    UUID projeto = criarProjeto(perfil, "Mansão de alvenaria em escala ampliada");
    Map<String, Object> snapshot = projetoComParedesInternas(500, 300, 6, "BLOCO_CERAMICO", 100);

    JsonNode salva = salvar(perfil, projeto, snapshot);

    assertThat(salva.path("paredesAdicionais")).hasSize(100);
    assertThat(salva.path("paredesAdicionais").get(99).path("id").asInt()).isEqualTo(100);
    assertThat(
            api.consultar(RotasApi.versaoAtual(perfil, projeto))
                .getBody()
                .path("snapshot")
                .path("paredesAdicionais"))
        .hasSize(100);
  }

  @Test
  void rejeitaMansaoComDuasMilParedesInternasSemAlterarVersaoSalva() {
    UUID perfil = criarPerfil();
    UUID projeto = criarProjeto(perfil, "Mansão além do limite de paredes");
    String rota = RotasApi.versoes(perfil, projeto);
    UUID versaoValida =
        idDaResposta(
            api.criar(
                rota,
                Map.of("snapshot", projetoComParedesInternas(500, 300, 6, "BLOCO_CERAMICO", 100))));
    Map<String, Object> snapshotExcessivo =
        projetoComParedesInternas(500, 300, 6, "BLOCO_CERAMICO", 2_000);

    ResponseEntity<JsonNode> resposta = api.criar(rota, Map.of("snapshot", snapshotExcessivo));

    assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    JsonNode atual = api.consultar(RotasApi.versaoAtual(perfil, projeto)).getBody();
    assertThat(atual.path("id").asText()).isEqualTo(versaoValida.toString());
    assertThat(atual.path("snapshot").path("paredesAdicionais")).hasSize(100);
  }

  private JsonNode salvar(UUID perfil, UUID projeto, Map<String, Object> snapshot) {
    ResponseEntity<JsonNode> resposta =
        api.criar(RotasApi.versoes(perfil, projeto), Map.of("snapshot", snapshot));
    assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(resposta.getBody()).isNotNull();
    JsonNode carregado =
        api.consultar(RotasApi.versaoAtual(perfil, projeto)).getBody().path("snapshot");
    assertThat(carregado).isEqualTo(resposta.getBody().path("snapshot"));
    return carregado;
  }

  private Map<String, Object> casaRetangular(
      double largura, double profundidade, double altura, String material) {
    Map<String, Object> valoresFrente = valoresParede(largura, altura, material);
    List<Map<String, Object>> paredes =
        List.of(
            paredeDaCasa("frente", 0, 0, 0, valoresFrente),
            paredeDaCasa("direita", largura, 0, 90, valoresParede(profundidade, altura, material)),
            paredeDaCasa(
                "fundos", largura, profundidade, 180, valoresParede(largura, altura, material)),
            paredeDaCasa(
                "esquerda", 0, profundidade, 270, valoresParede(profundidade, altura, material)));
    return Map.of("schemaVersion", 2, "paredeAtivaId", "frente", "paredes", paredes);
  }

  private Map<String, Object> projetoComParedesInternas(
      double largura, double profundidade, double altura, String material, int quantidade) {
    Map<String, Object> base = DadosTesteApi.snapshot(largura);
    @SuppressWarnings("unchecked")
    Map<String, Object> snapshot = (Map<String, Object>) base.get("snapshot");
    @SuppressWarnings("unchecked")
    Map<String, Object> valores = (Map<String, Object>) snapshot.get("valores");
    valores.put("altura", altura);
    valores.put("codigoMaterial", material);
    snapshot.put("schemaVersion", 3);
    List<Map<String, Object>> paredesInternas = new ArrayList<>(quantidade);
    for (int indice = 0; indice < quantidade; indice++) {
      double fracao = (indice + 1.0) / (quantidade + 1.0);
      if (indice % 2 == 0) {
        double x = largura * fracao;
        paredesInternas.add(paredeInterna(indice + 1, "X", x, 0, x, profundidade, altura));
      } else {
        double z = profundidade * fracao;
        paredesInternas.add(paredeInterna(indice + 1, "Z", 0, z, largura * fracao, z, altura));
      }
    }
    snapshot.put("paredesAdicionais", paredesInternas);
    return snapshot;
  }

  private Map<String, Object> valoresParede(double comprimento, double altura, String material) {
    Map<String, Object> requisicao = DadosTesteApi.snapshot(comprimento);
    @SuppressWarnings("unchecked")
    Map<String, Object> snapshot = (Map<String, Object>) requisicao.get("snapshot");
    @SuppressWarnings("unchecked")
    Map<String, Object> valores = new HashMap<>((Map<String, Object>) snapshot.get("valores"));
    valores.put("comprimento", comprimento);
    valores.put("altura", altura);
    valores.put("codigoMaterial", material);
    return valores;
  }

  private Map<String, Object> paredeDaCasa(
      String id, double x, double z, int orientacao, Map<String, Object> valores) {
    return Map.of(
        "id",
        id,
        "origemX",
        x,
        "origemZ",
        z,
        "orientacao",
        orientacao,
        "valores",
        valores,
        "aberturas",
        List.of());
  }

  private Map<String, Object> paredeInterna(
      int id,
      String eixo,
      double inicioX,
      double inicioZ,
      double fimX,
      double fimZ,
      double altura) {
    return Map.of(
        "id",
        id,
        "eixo",
        eixo,
        "inicioX",
        inicioX,
        "inicioZ",
        inicioZ,
        "fimX",
        fimX,
        "fimZ",
        fimZ,
        "baseY",
        0,
        "altura",
        altura,
        "espessura",
        0.15,
        "sentido",
        1);
  }
}
