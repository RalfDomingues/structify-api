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

class SolicitacoesVigasCompartilhadasE2E extends SuporteApiE2E {
  @Test
  void calculaEDevolveSolicitacoesPorHttp() {
    Map<String, Object> entrada =
        Map.of(
            "tramos",
            List.of(
                Map.of(
                    "identificador",
                    "viga-1:vao-1",
                    "comprimento",
                    4,
                    "largura",
                    0.19,
                    "altura",
                    0.40,
                    "fck",
                    25,
                    "trechos",
                    List.of(
                        Map.of(
                            "inicio",
                            0,
                            "fim",
                            4,
                            "permanenteInicio",
                            0,
                            "permanenteFim",
                            10,
                            "variavelInicio",
                            0,
                            "variavelFim",
                            0)))));

    ResponseEntity<JsonNode> resposta =
        api.criar(RotasApi.SOLICITACOES_VIGAS_COMPARTILHADAS, entrada);

    assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(resposta.getBody()).isNotNull();
    JsonNode tramo = resposta.getBody().path("tramos").get(0);
    assertThat(tramo.path("identificador").asText()).isEqualTo("viga-1:vao-1");
    assertThat(tramo.path("total").path("cargaTotal").asDouble()).isEqualTo(20);
    assertThat(tramo.path("total").path("reacaoA").asDouble())
        .isCloseTo(6.666667, org.assertj.core.data.Offset.offset(0.000001));
    assertThat(tramo.path("total").path("reacaoB").asDouble())
        .isCloseTo(13.333333, org.assertj.core.data.Offset.offset(0.000001));
  }

  @Test
  void rejeitaPerfilIncompletoPorHttp() {
    Map<String, Object> entrada =
        Map.of(
            "tramos",
            List.of(
                Map.of(
                    "identificador",
                    "viga-1:vao-1",
                    "comprimento",
                    4,
                    "largura",
                    0.19,
                    "altura",
                    0.40,
                    "fck",
                    25,
                    "trechos",
                    List.of(
                        Map.of(
                            "inicio",
                            0,
                            "fim",
                            3,
                            "permanenteInicio",
                            1,
                            "permanenteFim",
                            1,
                            "variavelInicio",
                            0,
                            "variavelFim",
                            0)))));

    ResponseEntity<JsonNode> resposta =
        api.criar(RotasApi.SOLICITACOES_VIGAS_COMPARTILHADAS, entrada);

    assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(resposta.getBody().path("mensagem").asText())
        .isEqualTo("O perfil de carga deve cobrir todo o comprimento do tramo");
  }
}
