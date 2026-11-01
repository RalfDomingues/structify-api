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
  void recusaApoioDaParede2QueCoincideComJanelaAposConverterCoordenadaGlobalParaLocal() {
    ResponseEntity<JsonNode> respostaComCoordenadasGlobais =
        api.criar(RotasApi.ANALISES, entradaParede2(List.of(4, 6)));

    assertThat(respostaComCoordenadasGlobais.getStatusCode()).isEqualTo(HttpStatus.OK);
    JsonNode resultadoAnterior = respostaComCoordenadasGlobais.getBody();
    assertThat(resultadoAnterior.path("areaBruta").asDouble()).isEqualTo(22.4);
    assertThat(resultadoAnterior.path("estimativaMaterial").path("quantidade").asInt())
        .isPositive();
    List<Double> posicoesRetornadas = new java.util.ArrayList<>();
    resultadoAnterior
        .path("distribuicaoEstrutural")
        .path("pilares")
        .forEach(pilar -> posicoesRetornadas.add(pilar.path("posicaoLongitudinal").asDouble()));
    assertThat(posicoesRetornadas).containsExactly(0.095, 4.0, 6.0, 7.905);

    ResponseEntity<JsonNode> respostaApoioSobreJanela =
        api.criar(RotasApi.ANALISES, entradaParede2(List.of(2, 4)));

    assertThat(respostaApoioSobreJanela.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(respostaApoioSobreJanela.getBody().toString())
        .contains("Um apoio intermediário coincide com uma abertura");
  }

  private Map<String, Object> entradaParede2(List<Integer> apoiosIntermediarios) {
    return Map.of(
        "comprimento",
        8,
        "altura",
        2.8,
        "espessura",
        0.09,
        "codigoMaterial",
        "BLOCO_CERAMICO",
        "aberturas",
        List.of(
            Map.of(
                "tipo",
                "JANELA",
                "largura",
                1.2,
                "altura",
                1.2,
                "quantidade",
                1,
                "centroHorizontal",
                1.8,
                "distanciaPiso",
                0.8),
            Map.of(
                "tipo",
                "JANELA",
                "largura",
                1.2,
                "altura",
                1.2,
                "quantidade",
                1,
                "centroHorizontal",
                5.25,
                "distanciaPiso",
                0.8),
            Map.of(
                "tipo",
                "JANELA",
                "largura",
                0.6,
                "altura",
                0.6,
                "quantidade",
                1,
                "centroHorizontal",
                7,
                "distanciaPiso",
                1.5)),
        "viga",
        Map.of("fck", 25),
        "pilar",
        Map.of("alturaLivre", 2.8),
        "posicoesApoiosIntermediarios",
        apoiosIntermediarios);
  }

  @Test
  void combinaReacoesDeDuasParedesEAcoesDaLajeNoMesmoPilarPorHttp() {
    JsonNode paredeA = analisarParedeComViga(4);
    JsonNode paredeB = analisarParedeComViga(3);
    double reacaoParedeA = reacaoExtremidade(paredeA);
    double reacaoParedeB = reacaoExtremidade(paredeB);

    ResponseEntity<JsonNode> individual =
        api.criar(
            RotasApi.PILARES_COMPARTILHADOS,
            entradaPilar(List.of(acao("PAREDE_1", reacaoParedeA), acao("LAJE_PERMANENTE", 5))));
    ResponseEntity<JsonNode> combinado =
        api.criar(
            RotasApi.PILARES_COMPARTILHADOS,
            entradaPilar(
                List.of(
                    acao("PAREDE_1", reacaoParedeA),
                    acao("PAREDE_2", reacaoParedeB),
                    acao("LAJE_PERMANENTE", 5),
                    Map.of(
                        "codigo",
                        "LAJE_SOBRECARGA",
                        "descricao",
                        "Sobrecarga da laje compartilhada",
                        "valorCaracteristico",
                        2,
                        "natureza",
                        "VARIAVEL"))));

    assertThat(individual.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(combinado.getStatusCode()).isEqualTo(HttpStatus.OK);
    JsonNode resultado = combinado.getBody();
    assertThat(parcela(resultado, "PAREDE_1").path("valorCaracteristico").asDouble())
        .isEqualTo(reacaoParedeA);
    assertThat(parcela(resultado, "PAREDE_2").path("valorCaracteristico").asDouble())
        .isEqualTo(reacaoParedeB);
    assertThat(parcela(resultado, "LAJE_PERMANENTE").path("valorCaracteristico").asDouble())
        .isEqualTo(5.0);
    assertThat(parcela(resultado, "LAJE_SOBRECARGA").path("valorCaracteristico").asDouble())
        .isEqualTo(2.0);
    assertThat(parcela(resultado, "PAREDE_1").path("valorDeCalculo").asDouble())
        .isCloseTo(reacaoParedeA * 1.5, org.assertj.core.data.Offset.offset(0.000001));
    assertThat(parcela(resultado, "PAREDE_2").path("valorDeCalculo").asDouble())
        .isCloseTo(reacaoParedeB * 1.5, org.assertj.core.data.Offset.offset(0.000001));
    assertThat(parcela(resultado, "LAJE_PERMANENTE").path("valorDeCalculo").asDouble())
        .isEqualTo(7.5);
    assertThat(parcela(resultado, "LAJE_SOBRECARGA").path("valorDeCalculo").asDouble())
        .isEqualTo(3.0);
    double solicitacaoEsperada = (reacaoParedeA + reacaoParedeB + 5 + 2) * 1.5;
    assertThat(resultado.path("solicitacaoVigaDeCalculo").asDouble())
        .isCloseTo(solicitacaoEsperada, org.assertj.core.data.Offset.offset(0.000001));
    JsonNode pesoPilar = parcela(resultado, "PESO_PROPRIO_PILAR");
    assertThat(pesoPilar.path("valorCaracteristico").asDouble())
        .isEqualTo(resultado.path("pesoProprioPilarCaracteristico").asDouble());
    assertThat(pesoPilar.path("coeficientePonderacao").asDouble()).isEqualTo(1.35);
    assertThat(resultado.path("coeficienteAdicionalGammaN").asDouble()).isEqualTo(1.0);
    assertThat(resultado.path("solicitacaoTotalDeCalculo").asDouble())
        .isCloseTo(
            solicitacaoEsperada + pesoPilar.path("valorDeCalculo").asDouble(),
            org.assertj.core.data.Offset.offset(0.000001));
    assertThat(resultado.path("solicitacaoTotalDeCalculo").asDouble())
        .isGreaterThan(individual.getBody().path("solicitacaoTotalDeCalculo").asDouble());
    assertThat(resultado.path("parcelasSolicitacao").toString())
        .contains("PAREDE_1", "PAREDE_2", "LAJE_PERMANENTE", "LAJE_SOBRECARGA");
    int parcelasPesoPilar = 0;
    for (JsonNode parcela : resultado.path("parcelasSolicitacao"))
      if ("PESO_PROPRIO_PILAR".equals(parcela.path("codigo").asText())) parcelasPesoPilar++;
    assertThat(parcelasPesoPilar).isEqualTo(1);
    assertThat(resultado.path("memoriaCalculo").asText()).isNotBlank();
    assertThat(resultado.path("menorDimensao").asDouble()).isPositive();
    assertThat(resultado.path("limiteCarga").isMissingNode()).isFalse();
  }

  private JsonNode analisarParedeComViga(double comprimento) {
    ResponseEntity<JsonNode> resposta =
        api.criar(
            RotasApi.ANALISES,
            Map.of(
                "comprimento",
                comprimento,
                "altura",
                2.8,
                "espessura",
                0.09,
                "codigoMaterial",
                "BLOCO_CERAMICO",
                "aberturas",
                List.of(),
                "viga",
                Map.of("fck", 25)));
    assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(resposta.getBody().path("distribuicaoEstrutural").path("paineis")).isNotEmpty();
    assertThat(resposta.getBody().path("areaBruta").asDouble()).isPositive();
    assertThat(resposta.getBody().path("estimativaMaterial").isMissingNode()).isFalse();
    return resposta.getBody();
  }

  private double reacaoExtremidade(JsonNode parede) {
    JsonNode viga =
        parede.path("distribuicaoEstrutural").path("paineis").get(0).path("resultadoViga");
    assertThat(viga.path("reacaoApoioB").asDouble()).isPositive();
    assertThat(viga.path("memoriaCalculo").asText()).isNotBlank();
    return viga.path("reacaoApoioB").asDouble();
  }

  private JsonNode parcela(JsonNode resultado, String codigo) {
    for (JsonNode parcela : resultado.path("parcelasSolicitacao"))
      if (codigo.equals(parcela.path("codigo").asText())) return parcela;
    throw new AssertionError("Parcela de solicitação ausente: " + codigo);
  }

  private Map<String, Object> entradaPilar(List<Map<String, Object>> acoes) {
    return Map.of("alturaLivre", 2.8, "fck", 25, "posicao", "CANTO", "acoes", acoes);
  }

  private Map<String, Object> acao(String codigo, double valor) {
    return Map.of(
        "codigo",
        codigo,
        "descricao",
        codigo,
        "valorCaracteristico",
        valor,
        "natureza",
        "PERMANENTE");
  }

  @Test
  void predimensionaPilarComAcoesDeVigaELajePorHttp() {
    Map<String, Object> entrada =
        Map.of(
            "alturaLivre",
            2.8,
            "fck",
            25,
            "posicao",
            "INTERMEDIARIO",
            "acoes",
            List.of(
                Map.of(
                    "codigo",
                    "PESO_PROPRIO_VIGA",
                    "descricao",
                    "Peso da viga",
                    "valorCaracteristico",
                    2,
                    "natureza",
                    "PERMANENTE"),
                Map.of(
                    "codigo",
                    "LAJE_SOBRECARGA",
                    "descricao",
                    "Sobrecarga da laje",
                    "valorCaracteristico",
                    10,
                    "natureza",
                    "VARIAVEL")));

    ResponseEntity<JsonNode> resposta = api.criar(RotasApi.PILARES_COMPARTILHADOS, entrada);

    assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(resposta.getBody().path("codigoRegra").asText()).isEqualTo("PILAR-GEO-001");
    assertThat(resposta.getBody().path("parcelasSolicitacao").size()).isEqualTo(3);
    assertThat(
            resposta
                .getBody()
                .path("parcelasSolicitacao")
                .get(0)
                .path("coeficientePonderacao")
                .asDouble())
        .isEqualTo(1.35);
    assertThat(
            resposta
                .getBody()
                .path("parcelasSolicitacao")
                .get(1)
                .path("coeficientePonderacao")
                .asDouble())
        .isEqualTo(1.5);
    assertThat(resposta.getBody().path("solicitacaoTotalDeCalculo").asDouble())
        .isCloseTo(21.11145, org.assertj.core.data.Offset.offset(0.000001));
  }

  @Test
  void rejeitaAcoesAusentesValoresNegativosEPosicaoDesconhecidaPorHttp() {
    assertThat(
            api.criar(
                    RotasApi.PILARES_COMPARTILHADOS,
                    Map.of("alturaLivre", 2.8, "fck", 25, "posicao", "CANTO", "acoes", List.of()))
                .getStatusCode())
        .isEqualTo(HttpStatus.BAD_REQUEST);
    ResponseEntity<JsonNode> valorNegativo =
        api.criar(
            RotasApi.PILARES_COMPARTILHADOS,
            Map.of(
                "alturaLivre",
                2.8,
                "fck",
                25,
                "posicao",
                "CANTO",
                "acoes",
                List.of(
                    Map.of(
                        "codigo",
                        "LAJE_SOBRECARGA",
                        "descricao",
                        "Sobrecarga",
                        "valorCaracteristico",
                        -1,
                        "natureza",
                        "VARIAVEL"))));
    assertThat(valorNegativo.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    ResponseEntity<JsonNode> posicaoDesconhecida =
        api.criar(
            RotasApi.PILARES_COMPARTILHADOS,
            Map.of(
                "alturaLivre",
                2.8,
                "fck",
                25,
                "posicao",
                "CENTRO",
                "acoes",
                List.of(
                    Map.of(
                        "codigo",
                        "LAJE_SOBRECARGA",
                        "descricao",
                        "Sobrecarga",
                        "valorCaracteristico",
                        1,
                        "natureza",
                        "VARIAVEL"))));
    assertThat(posicaoDesconhecida.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
  }
}
