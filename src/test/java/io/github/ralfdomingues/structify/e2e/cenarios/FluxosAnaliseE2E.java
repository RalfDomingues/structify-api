package io.github.ralfdomingues.structify.e2e.cenarios;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.ralfdomingues.structify.e2e.constantes.RotasApi;
import io.github.ralfdomingues.structify.e2e.factory.DadosTesteApi;
import io.github.ralfdomingues.structify.e2e.suporte.SuporteApiE2E;
import java.util.List;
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
    // Oráculo: 12 m² × 0,14 m (espessura canônica para a entrada de 0,15 m) = 1,68 m³.
    assertThat(resposta.getBody().path("volume").asDouble()).isEqualTo(1.68);
  }

  @Test
  void rejeitaDimensaoEMaterialInvalidosPorHttp() {
    assertThat(
            api.criar(
                    RotasApi.ANALISES,
                    Map.of(
                        "comprimento",
                        0,
                        "altura",
                        3,
                        "espessura",
                        0.15,
                        "codigoMaterial",
                        "BLOCO_CERAMICO"))
                .getStatusCode())
        .isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(
            api.criar(
                    RotasApi.ANALISES,
                    Map.of(
                        "comprimento",
                        4,
                        "altura",
                        3,
                        "espessura",
                        0.15,
                        "codigoMaterial",
                        "INEXISTENTE"))
                .getStatusCode())
        .isEqualTo(HttpStatus.BAD_REQUEST);
  }

  @Test
  void aceitaVigaSemLarguraInformadaEPredimensionaAutomaticamentePorHttp() {
    Map<String, Object> entrada =
        Map.of(
            "comprimento",
            4,
            "altura",
            3,
            "espessura",
            0.15,
            "codigoMaterial",
            "BLOCO_CERAMICO",
            "aberturas",
            List.of(),
            "viga",
            Map.of("fck", 25));

    ResponseEntity<JsonNode> resposta = api.criar(RotasApi.ANALISES, entrada);

    assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
    JsonNode viga =
        resposta
            .getBody()
            .path("distribuicaoEstrutural")
            .path("paineis")
            .get(0)
            .path("resultadoViga");
    assertThat(viga.path("codigoRegraGeometrica").asText()).isEqualTo("VIGA-GEO-001");
    assertThat(viga.path("largura").asDouble()).isEqualTo(0.12);
    assertThat(viga.path("memoriaCalculo").asText()).contains("selecionada automaticamente");
  }

  @Test
  void preservaHipotesesERessalvasDosLimitesDeVedacaoEContravergaNoContratoHttp() {
    JsonNode alvenaria =
        analisar(
            Map.of(
                "comprimento",
                8,
                "altura",
                2.8,
                "espessura",
                0.09,
                "codigoMaterial",
                "BLOCO_CERAMICO",
                "aberturas",
                List.of()));
    JsonNode resistenciaAlvenaria = regra(alvenaria, "RESISTENCIA_PAREDE_001");
    assertThat(resistenciaAlvenaria.path("estadoVerificacaoEstrutural").asText())
        .isEqualTo("NAO_VERIFICADO");
    assertThat(resistenciaAlvenaria.path("confiabilidadeRegra").asText())
        .isEqualTo("REFERENCIA BRUTA FORA DA FAIXA DE ESBELTEZ");
    assertThat(resistenciaAlvenaria.path("limitacoes").asText())
        .contains("produto real", "excentricidade", "aberturas");

    JsonNode madeira =
        analisar(
            Map.of(
                "comprimento",
                8,
                "altura",
                2.8,
                "espessura",
                0.10,
                "codigoMaterial",
                "TABUA_E_MATA_JUNTA",
                "aberturas",
                List.of()));
    JsonNode resistenciaMadeira = regra(madeira, "RESISTENCIA_PAREDE_001");
    assertThat(resistenciaMadeira.path("estadoVerificacaoEstrutural").asText())
        .isEqualTo("NAO_VERIFICADO");
    assertThat(resistenciaMadeira.path("confiabilidadeRegra").asText())
        .isEqualTo("MODELO TEORICO CONDICIONAL");
    assertThat(resistenciaMadeira.path("limitacoes").asText())
        .contains("Sem vínculos confirmados", "não é resistência de cálculo");

    JsonNode comJanela =
        analisar(
            Map.of(
                "comprimento",
                4,
                "altura",
                3,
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
                        2,
                        "distanciaPiso",
                        0.8))));
    JsonNode contraverga =
        elemento(comJanela, "CONTRAVERGA").path("solicitacao").path("limiteCarga");
    assertThat(contraverga.path("estado").asText()).isEqualTo("CALCULADO_COMPARAVEL");
    assertThat(contraverga.path("limitacoes").asText())
        .contains("apoio contínuo inferior", "ação do caixilho", "fissuração");
  }

  private JsonNode analisar(Map<String, Object> entrada) {
    ResponseEntity<JsonNode> resposta = api.criar(RotasApi.ANALISES, entrada);
    assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(resposta.getBody()).isNotNull();
    return resposta.getBody();
  }

  private JsonNode regra(JsonNode analise, String codigo) {
    for (JsonNode regra : analise.path("resultadosRegrasTecnicas"))
      if (codigo.equals(regra.path("codigoRegra").asText())) return regra;
    throw new AssertionError("Regra ausente: " + codigo);
  }

  private JsonNode elemento(JsonNode analise, String tipo) {
    for (JsonNode elemento : analise.path("elementosVao"))
      if (tipo.equals(elemento.path("tipoElemento").asText())) return elemento;
    throw new AssertionError("Elemento de vão ausente: " + tipo);
  }
}
