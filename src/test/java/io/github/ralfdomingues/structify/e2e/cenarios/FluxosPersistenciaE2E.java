package io.github.ralfdomingues.structify.e2e.cenarios;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.ralfdomingues.structify.e2e.constantes.RotasApi;
import io.github.ralfdomingues.structify.e2e.factory.DadosTesteApi;
import io.github.ralfdomingues.structify.e2e.suporte.SuporteApiE2E;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class FluxosPersistenciaE2E extends SuporteApiE2E {
  @Test
  void criaRenomeiaListaEArquivaPerfil() {
    UUID usuarioId = criarPerfil();
    String novoNome = "Perfil atualizado E2E " + UUID.randomUUID();

    ResponseEntity<JsonNode> alteracao =
        api.alterar(RotasApi.perfil(usuarioId), DadosTesteApi.nome(novoNome));
    assertThat(alteracao.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(alteracao.getBody().path("nome").asText()).isEqualTo(novoNome);
    assertThat(
            api.alterar(RotasApi.perfil(usuarioId), DadosTesteApi.nome(novoNome)).getStatusCode())
        .isEqualTo(HttpStatus.OK);
    assertThat(
            api.alterar(RotasApi.perfil(usuarioId), DadosTesteApi.nome(novoNome.toUpperCase()))
                .getStatusCode())
        .isEqualTo(HttpStatus.OK);
    assertThat(api.consultar(RotasApi.PERFIS).getBody().toString()).contains(usuarioId.toString());

    assertThat(api.excluir(RotasApi.perfil(usuarioId)).getStatusCode())
        .isEqualTo(HttpStatus.NO_CONTENT);
    assertThat(api.consultar(RotasApi.PERFIS).getBody().toString())
        .doesNotContain(usuarioId.toString());
    assertThat(api.alterar(RotasApi.perfil(usuarioId), DadosTesteApi.nome("Outro")).getStatusCode())
        .isEqualTo(HttpStatus.NOT_FOUND);
  }

  @Test
  void criaRenomeiaEArquivaProjetoComOrigemDoNavegador() {
    UUID usuarioId = criarPerfil();
    UUID projetoId = criarProjeto(usuarioId, "Projeto inicial");
    String rota = RotasApi.projeto(usuarioId, projetoId);

    assertThat(api.alterar(rota, DadosTesteApi.nome("Projeto renomeado")).getStatusCode())
        .isEqualTo(HttpStatus.OK);
    assertThat(api.alterar(rota, DadosTesteApi.nome("PROJETO RENOMEADO")).getStatusCode())
        .isEqualTo(HttpStatus.OK);
    assertThat(api.consultar(RotasApi.projetos(usuarioId)).getBody().toString())
        .contains("PROJETO RENOMEADO");
    ResponseEntity<JsonNode> exclusao = api.excluir(rota);
    assertThat(exclusao.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    assertThat(exclusao.getHeaders().getAccessControlAllowOrigin())
        .as("headers da resposta de exclusão: %s", exclusao.getHeaders())
        .isEqualTo(RotasApi.ORIGEM_FRONTEND);
    assertThat(api.consultar(RotasApi.projetos(usuarioId)).getBody().toString())
        .doesNotContain(projetoId.toString());
  }

  @Test
  void salvaDuasVersoesECarregaUltimoSnapshot() {
    UUID usuarioId = criarPerfil();
    UUID projetoId = criarProjeto(usuarioId, "Projeto versionado");
    String rotaAtual = RotasApi.versaoAtual(usuarioId, projetoId);
    assertThat(api.consultar(rotaAtual).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

    UUID primeiraVersao =
        idDaResposta(api.criar(RotasApi.versoes(usuarioId, projetoId), DadosTesteApi.snapshot(4)));
    UUID segundaVersao =
        idDaResposta(
            api.criar(
                RotasApi.versoes(usuarioId, projetoId), DadosTesteApi.snapshot(5, primeiraVersao)));
    ResponseEntity<JsonNode> atual = api.consultar(rotaAtual);
    assertThat(atual.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(atual.getBody().path("id").asText()).isEqualTo(segundaVersao.toString());
    assertThat(atual.getBody().path("numeroVersao").asLong()).isEqualTo(2);
    assertThat(atual.getBody().path("versaoPaiId").asText()).isEqualTo(primeiraVersao.toString());
    assertThat(atual.getBody().path("snapshot").path("valores").path("comprimento").asDouble())
        .isEqualTo(5);

    assertThat(api.excluir(RotasApi.projeto(usuarioId, projetoId)).getStatusCode())
        .isEqualTo(HttpStatus.NO_CONTENT);
    assertThat(api.consultar(rotaAtual).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
  }

  @Test
  void navegaHistoricoECriaVersaoFilhaDaVersaoSelecionada() {
    UUID usuarioId = criarPerfil();
    UUID projetoId = criarProjeto(usuarioId, "Projeto com ramificações");
    String rotaVersoes = RotasApi.versoes(usuarioId, projetoId);
    UUID v1 = idDaResposta(api.criar(rotaVersoes, DadosTesteApi.snapshot(4)));
    UUID v2 = idDaResposta(api.criar(rotaVersoes, DadosTesteApi.snapshot(5, v1)));
    UUID v3 = idDaResposta(api.criar(rotaVersoes, DadosTesteApi.snapshot(6, v2)));
    UUID v4 = idDaResposta(api.criar(rotaVersoes, DadosTesteApi.snapshot(7, v3)));

    var historico = api.consultar(rotaVersoes).getBody();
    assertThat(historico).hasSize(4);
    assertThat(historico.get(1).path("id").asText()).isEqualTo(v2.toString());
    assertThat(historico.get(2).path("versaoPaiId").asText()).isEqualTo(v2.toString());
    assertThat(historico.get(3).path("id").asText()).isEqualTo(v4.toString());
    assertThat(historico.get(3).path("versaoPaiId").asText()).isEqualTo(v3.toString());
    var selecao =
        api.alterar(RotasApi.selecionarVersao(usuarioId, projetoId, v2), java.util.Map.of());
    assertThat(selecao.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(selecao.getBody().path("id").asText()).isEqualTo(v2.toString());
    UUID v5 = idDaResposta(api.criar(rotaVersoes, DadosTesteApi.snapshot(8, v2)));

    var atualizado = api.consultar(rotaVersoes).getBody();
    assertThat(atualizado).hasSize(5);
    assertThat(atualizado.get(2).path("id").asText()).isEqualTo(v3.toString());
    assertThat(atualizado.get(3).path("id").asText()).isEqualTo(v4.toString());
    assertThat(atualizado.get(4).path("numeroVersao").asLong()).isEqualTo(5);
    assertThat(atualizado.get(4).path("id").asText()).isEqualTo(v5.toString());
    assertThat(atualizado.get(4).path("versaoPaiId").asText()).isEqualTo(v2.toString());
    assertThat(
            api.consultar(RotasApi.versaoAtual(usuarioId, projetoId)).getBody().path("id").asText())
        .isEqualTo(v5.toString());
  }

  @Test
  @SuppressWarnings("unchecked")
  void salvaERecarregaConfiguracaoCompletaDoDesenho() {
    UUID usuarioId = criarPerfil();
    UUID projetoId = criarProjeto(usuarioId, "Projeto com desenho completo");
    Map<String, Object> requisicao = DadosTesteApi.snapshot(8);
    Map<String, Object> snapshot = (Map<String, Object>) requisicao.get("snapshot");
    Map<String, Object> valores = (Map<String, Object>) snapshot.get("valores");
    Map<String, Object> viga = (Map<String, Object>) valores.get("viga");
    Map<String, Object> pilar = (Map<String, Object>) valores.get("pilar");
    viga.put("largura", 30);
    viga.put("fck", 25);
    viga.put("comprimentoLaje", 4);
    viga.put("larguraLaje", 3);
    viga.put("espessuraLaje", 10);
    viga.put("tipoUsoLaje", "RESIDENCIAL_GERAL");
    pilar.put("incluir", true);
    pilar.put("alturaLivre", 2.8);
    snapshot.put(
        "aberturas",
        List.of(
            Map.of(
                "tipo",
                "JANELA",
                "largura",
                1.2,
                "unidadeLargura",
                "m",
                "altura",
                1.1,
                "unidadeAltura",
                "m",
                "centroHorizontal",
                2,
                "distanciaPiso",
                0.9,
                "unidadeDistanciaPiso",
                "m")));

    ResponseEntity<JsonNode> salva = api.criar(RotasApi.versoes(usuarioId, projetoId), requisicao);
    assertThat(salva.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    JsonNode carregado =
        api.consultar(RotasApi.versaoAtual(usuarioId, projetoId)).getBody().path("snapshot");
    assertThat(carregado).isEqualTo(salva.getBody().path("snapshot"));
    assertThat(carregado.path("valores").path("viga").path("largura").asInt()).isEqualTo(30);
    assertThat(carregado.path("valores").path("viga").path("espessuraLaje").asInt()).isEqualTo(10);
    assertThat(carregado.path("valores").path("pilar").path("incluir").asBoolean()).isTrue();
    assertThat(carregado.path("aberturas").size()).isEqualTo(1);
    assertThat(carregado.path("aberturas").get(0).path("largura").asDouble()).isEqualTo(1.2);
  }

  @Test
  @SuppressWarnings("unchecked")
  void evoluiParedeAntigaParaCasaSemInvalidarAVersaoOriginal() {
    UUID usuarioId = criarPerfil();
    UUID projetoId = criarProjeto(usuarioId, "Projeto evoluído para casa");
    String rota = RotasApi.versoes(usuarioId, projetoId);
    UUID versaoParede = idDaResposta(api.criar(rota, DadosTesteApi.snapshot(8)));
    Map<String, Object> requisicao = DadosTesteApi.snapshot(8, versaoParede);
    Map<String, Object> snapshotParede = (Map<String, Object>) requisicao.get("snapshot");
    Object valores = snapshotParede.get("valores");
    Object aberturas = snapshotParede.get("aberturas");
    Map<String, Object> valoresLado = new HashMap<>((Map<String, Object>) valores);
    valoresLado.put("comprimento", 6);
    var paredes =
        List.of(
            Map.of(
                "id",
                "frente",
                "origemX",
                0,
                "origemZ",
                0,
                "orientacao",
                0,
                "valores",
                valores,
                "aberturas",
                aberturas),
            Map.of(
                "id",
                "direita",
                "origemX",
                8,
                "origemZ",
                0,
                "orientacao",
                90,
                "valores",
                valoresLado,
                "aberturas",
                List.of()),
            Map.of(
                "id",
                "fundos",
                "origemX",
                8,
                "origemZ",
                6,
                "orientacao",
                180,
                "valores",
                valores,
                "aberturas",
                List.of()),
            Map.of(
                "id",
                "esquerda",
                "origemX",
                0,
                "origemZ",
                6,
                "orientacao",
                270,
                "valores",
                valoresLado,
                "aberturas",
                List.of()));
    requisicao.put(
        "snapshot", Map.of("schemaVersion", 2, "paredeAtivaId", "frente", "paredes", paredes));

    ResponseEntity<JsonNode> salva = api.criar(rota, requisicao);
    assertThat(salva.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(salva.getBody().path("formatoVersao").asInt()).isEqualTo(2);
    assertThat(salva.getBody().path("snapshot").path("paredes").size()).isEqualTo(4);
    assertThat(api.consultar(RotasApi.versaoAtual(usuarioId, projetoId)).getBody().path("snapshot"))
        .isEqualTo(salva.getBody().path("snapshot"));
    var antiga =
        api.alterar(RotasApi.selecionarVersao(usuarioId, projetoId, versaoParede), Map.of());
    assertThat(antiga.getBody().path("formatoVersao").asInt()).isEqualTo(1);
    assertThat(antiga.getBody().path("snapshot").path("valores").path("comprimento").asDouble())
        .isEqualTo(8);
  }

  @Test
  void salvamentosSimultaneosComMesmaBaseNaoSobrescrevemOPrimeiro() throws Exception {
    UUID usuarioId = criarPerfil();
    UUID projetoId = criarProjeto(usuarioId, "Projeto concorrente");
    String rota = RotasApi.versoes(usuarioId, projetoId);
    CountDownLatch inicio = new CountDownLatch(1);

    try (var executor = Executors.newFixedThreadPool(2)) {
      var primeira =
          executor.submit(
              () -> {
                inicio.await();
                return api.criar(rota, DadosTesteApi.snapshot(4));
              });
      var segunda =
          executor.submit(
              () -> {
                inicio.await();
                return api.criar(rota, DadosTesteApi.snapshot(5));
              });
      inicio.countDown();
      ResponseEntity<JsonNode> respostaUm = primeira.get(15, TimeUnit.SECONDS);
      ResponseEntity<JsonNode> respostaDois = segunda.get(15, TimeUnit.SECONDS);
      assertThat(java.util.List.of(respostaUm.getStatusCode(), respostaDois.getStatusCode()))
          .containsExactlyInAnyOrder(HttpStatus.CREATED, HttpStatus.CONFLICT);
      assertThat(
              api.consultar(RotasApi.versaoAtual(usuarioId, projetoId))
                  .getBody()
                  .path("numeroVersao")
                  .asLong())
          .isEqualTo(1);
    }
  }

  @Test
  void rejeitaSalvamentoObsoletoSemAlterarVersaoAtual() {
    UUID usuarioId = criarPerfil();
    UUID projetoId = criarProjeto(usuarioId, "Projeto com conflito de versão");
    String rota = RotasApi.versoes(usuarioId, projetoId);
    UUID primeiraVersao = idDaResposta(api.criar(rota, DadosTesteApi.snapshot(4)));
    UUID segundaVersao = idDaResposta(api.criar(rota, DadosTesteApi.snapshot(5, primeiraVersao)));

    assertThat(api.criar(rota, DadosTesteApi.snapshot(6, primeiraVersao)).getStatusCode())
        .isEqualTo(HttpStatus.CONFLICT);
    var atual = api.consultar(RotasApi.versaoAtual(usuarioId, projetoId));
    assertThat(atual.getBody().path("id").asText()).isEqualTo(segundaVersao.toString());
    assertThat(atual.getBody().path("snapshot").path("valores").path("comprimento").asDouble())
        .isEqualTo(5);
  }

  @Test
  void naoPermiteOperacoesEmProjetoDeOutroPerfil() {
    UUID dono = criarPerfil();
    UUID outroPerfil = criarPerfil();
    UUID projetoId = criarProjeto(dono, "Projeto reservado ao perfil");
    idDaResposta(api.criar(RotasApi.versoes(dono, projetoId), DadosTesteApi.snapshot(4)));

    assertThat(api.consultar(RotasApi.projetos(outroPerfil)).getBody().toString())
        .doesNotContain(projetoId.toString());
    assertThat(api.consultar(RotasApi.versaoAtual(outroPerfil, projetoId)).getStatusCode())
        .isEqualTo(HttpStatus.NOT_FOUND);
    assertThat(
            api.alterar(RotasApi.projeto(outroPerfil, projetoId), DadosTesteApi.nome("Outro nome"))
                .getStatusCode())
        .isEqualTo(HttpStatus.NOT_FOUND);
    assertThat(api.excluir(RotasApi.projeto(outroPerfil, projetoId)).getStatusCode())
        .isEqualTo(HttpStatus.NOT_FOUND);
    assertThat(api.consultar(RotasApi.versaoAtual(dono, projetoId)).getStatusCode())
        .isEqualTo(HttpStatus.OK);
  }

  @Test
  void rejeitaNomesDuplicadosEVersionamentoInvalido() {
    String nomePerfil = "Perfil duplicado E2E " + UUID.randomUUID();
    UUID usuarioId = criarPerfil(nomePerfil);
    UUID projetoId = criarProjeto(usuarioId, "Projeto único");
    assertThat(
            api.criar(RotasApi.PERFIS, DadosTesteApi.nome(nomePerfil.toUpperCase()))
                .getStatusCode())
        .isEqualTo(HttpStatus.CONFLICT);
    assertThat(api.criar(RotasApi.PERFIS, DadosTesteApi.nome(" ")).getStatusCode())
        .isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(api.criar(RotasApi.PERFIS, DadosTesteApi.nome("x".repeat(81))).getStatusCode())
        .isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(
            api.criar(RotasApi.projetos(usuarioId), DadosTesteApi.nome("projeto ÚNICO"))
                .getStatusCode())
        .isEqualTo(HttpStatus.CONFLICT);
    assertThat(api.criar(RotasApi.projetos(usuarioId), DadosTesteApi.nome(" ")).getStatusCode())
        .isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(
            api.criar(RotasApi.projetos(usuarioId), DadosTesteApi.nome("x".repeat(101)))
                .getStatusCode())
        .isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(
            api.criar(
                    RotasApi.versoes(usuarioId, projetoId),
                    java.util.Map.of("snapshot", java.util.Map.of("schemaVersion", 2)))
                .getStatusCode())
        .isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(
            api.criar(
                    RotasApi.versoes(usuarioId, projetoId),
                    java.util.Map.of(
                        "snapshot",
                        java.util.Map.of("schemaVersion", 1, "valores", java.util.Map.of())))
                .getStatusCode())
        .isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(
            api.criar(
                    RotasApi.versoes(usuarioId, projetoId),
                    java.util.Map.of(
                        "snapshot",
                        java.util.Map.of("schemaVersion", 1, "aberturas", java.util.List.of())))
                .getStatusCode())
        .isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(api.consultar(RotasApi.versaoAtual(usuarioId, projetoId)).getStatusCode())
        .isEqualTo(HttpStatus.NOT_FOUND);
  }

  @Test
  @SuppressWarnings("unchecked")
  void rejeitaSnapshotComMaterialUnidadeOuAberturaInvalidos() {
    UUID usuarioId = criarPerfil();
    UUID projetoId = criarProjeto(usuarioId, "Projeto com snapshot validado");
    String rota = RotasApi.versoes(usuarioId, projetoId);

    for (String campo : java.util.List.of("codigoMaterial", "unidadeComprimento", "comprimento")) {
      var requisicao = DadosTesteApi.snapshot(4);
      var snapshot = (java.util.Map<String, Object>) requisicao.get("snapshot");
      var valores = (java.util.Map<String, Object>) snapshot.get("valores");
      valores.put(
          campo,
          switch (campo) {
            case "codigoMaterial" -> "MATERIAL_INEXISTENTE";
            case "unidadeComprimento" -> "km";
            default -> 1_000_000_001;
          });
      assertThat(api.criar(rota, requisicao).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
    var requisicao = DadosTesteApi.snapshot(4);
    var snapshot = (java.util.Map<String, Object>) requisicao.get("snapshot");
    snapshot.put("aberturas", java.util.List.of(java.util.Map.of("tipo", "PORTA")));
    assertThat(api.criar(rota, requisicao).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(api.consultar(RotasApi.versaoAtual(usuarioId, projetoId)).getStatusCode())
        .isEqualTo(HttpStatus.NOT_FOUND);
  }

  @ParameterizedTest
  @MethodSource("metodosDeEdicao")
  void autorizaPreflightDosMetodosDeEdicao(HttpMethod metodo) {
    ResponseEntity<JsonNode> resposta =
        api.preflight(RotasApi.projeto(UUID.randomUUID(), UUID.randomUUID()), metodo);
    assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(resposta.getHeaders().getAccessControlAllowOrigin())
        .as("headers da resposta preflight: %s", resposta.getHeaders())
        .isEqualTo(RotasApi.ORIGEM_FRONTEND);
    assertThat(resposta.getHeaders().getAccessControlAllowMethods()).contains(metodo);
  }

  static java.util.stream.Stream<HttpMethod> metodosDeEdicao() {
    return java.util.stream.Stream.of(HttpMethod.PUT, HttpMethod.DELETE);
  }
}
