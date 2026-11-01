package io.github.ralfdomingues.structify.api.analisegeometrica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.ralfdomingues.structify.api.error.GlobalExceptionHandler;
import io.github.ralfdomingues.structify.service.analisegeometrica.AnaliseGeometricaService;
import io.github.ralfdomingues.structify.service.analisegeometrica.ComandoAnaliseGeometrica;
import io.github.ralfdomingues.structify.service.analisegeometrica.ResultadoCasoUsoAnaliseGeometrica;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AnaliseGeometricaRequestsAninhadasHttpTest {
  private final ServicoContador service = new ServicoContador();
  private final MockMvc api =
      MockMvcBuilders.standaloneSetup(new AnaliseGeometricaController(service))
          .setControllerAdvice(new GlobalExceptionHandler())
          .build();
  private final ObjectMapper json = new ObjectMapper();
  private static final String BASE =
      """
		{"comprimento":4,"altura":3,"espessura":0.15,"codigoMaterial":"BLOCO_CERAMICO",
		"viga":{"largura":0.19,"fck":25}}
		""";

  @Test
  void rejeitaConstraintsDosObjetosAninhadosComCaminhoDeCampo() throws Exception {
    List<CasoInvalido> casos =
        List.of(
            caso(BASE.replace("\"largura\":0.19", "\"largura\":0.11"), "viga.largura"),
            caso(BASE.replace("\"fck\":25", "\"fck\":19"), "viga.fck"),
            caso(
                BASE.replace("\"fck\":25", "\"fck\":25,\"cargaLajePorArea\":-0.01"),
                "viga.cargaLajePorArea"),
            caso(
                BASE.replace("\"fck\":25", "\"fck\":25,\"areaInfluenciaLaje\":0"),
                "viga.areaInfluenciaLaje"),
            caso(BASE.replace("\"fck\":25", "\"fck\":25,\"vaoLaje\":0"), "viga.vaoLaje"),
            caso(
                BASE.replace("\"fck\":25", "\"fck\":25,\"espessuraLaje\":0"), "viga.espessuraLaje"),
            caso(
                BASE.replace("\"fck\":25", "\"fck\":25,\"sobrecargaPersonalizadaLaje\":-0.01"),
                "viga.sobrecargaPersonalizadaLaje"),
            caso(
                BASE.replace("\"fck\":25", "\"fck\":25,\"cargaAdicionalLinear\":-0.01"),
                "viga.cargaAdicionalLinear"),
            caso(
                BASE.replace("\"fck\":25", "\"fck\":25},\"pilar\":{\"alturaLivre\":0}"),
                "pilar.alturaLivre"),
            caso(
                BASE.replace("\"fck\":25", "\"fck\":25},\"pilar\":{\"alturaLivre\":null}"),
                "pilar.alturaLivre"),
            caso(
                BASE.replace(
                    "\"fck\":25",
                    "\"fck\":25},\"pilar\":{\"alturaLivre\":2,\"menorDimensao\":0.1399}"),
                "pilar.menorDimensao"),
            caso(
                BASE.replace("\"fck\":25", "\"fck\":25},\"estruturaMadeira\":{\"larguraPilar\":0}"),
                "estruturaMadeira.larguraPilar"),
            caso(
                BASE.replace(
                    "\"fck\":25",
                    "\"fck\":25},\"estruturaMadeira\":{\"larguraPilar\":0.10,"
                        + "\"pisoSuperior\":{\"profundidade\":0,\"espessura\":0.03}}"),
                "estruturaMadeira.pisoSuperior.profundidade"),
            caso(
                BASE.replace(
                    "\"fck\":25",
                    "\"fck\":25},\"estruturaMadeira\":{\"larguraPilar\":0.10,"
                        + "\"pisoSuperior\":{\"profundidade\":3,\"espessura\":0.03,\"sobrecargaPersonalizada\":-0.01}}"),
                "estruturaMadeira.pisoSuperior.sobrecargaPersonalizada"),
            caso(
                BASE.replace(
                    "\"fck\":25",
                    "\"fck\":25},\"estruturaMadeira\":{\"larguraPilar\":0.10,"
                        + "\"pisoSuperior\":{\"profundidade\":3,\"espessura\":0}}"),
                "estruturaMadeira.pisoSuperior.espessura"),
            caso(
                BASE.replace(
                    "\"fck\":25",
                    "\"fck\":25},\"estruturaMadeira\":{\"larguraPilar\":0.10,"
                        + "\"cargaPisoCompartilhadoPermanente\":-0.01}"),
                "estruturaMadeira.cargaPisoCompartilhadoPermanente"),
            caso(
                BASE.replace(
                    "\"fck\":25",
                    "\"fck\":25},\"estruturaMadeira\":{\"larguraPilar\":0.10,"
                        + "\"cargaPisoCompartilhadoVariavel\":-0.01}"),
                "estruturaMadeira.cargaPisoCompartilhadoVariavel"),
            caso(
                BASE.replace(
                    "\"fck\":25",
                    "\"fck\":25},\"estruturaMadeira\":{\"larguraPilar\":0.10,"
                        + "\"pisoSuperior\":{\"profundidade\":3,\"espessura\":0.03,\"apoiosIntermediarios\":[0]}}"),
                "estruturaMadeira.pisoSuperior.apoiosIntermediarios[0]"),
            caso(
                BASE.substring(0, BASE.lastIndexOf('}')) + ",\"posicoesApoiosIntermediarios\":[0]}",
                "posicoesApoiosIntermediarios[0]"),
            caso(
                BASE.substring(0, BASE.lastIndexOf('}'))
                    + ",\"posicoesApoiosIntermediarios\":[null]}",
                "posicoesApoiosIntermediarios[0]"));

    for (CasoInvalido caso : casos) {
      String resposta =
          api.perform(
                  post("/api/analises-geometricas")
                      .contentType(MediaType.APPLICATION_JSON)
                      .content(caso.corpo()))
              .andExpect(status().isBadRequest())
              .andReturn()
              .getResponse()
              .getContentAsString(StandardCharsets.UTF_8);
      var campos = json.readTree(resposta).path("campos");
      assertThat(
              StreamSupport.stream(campos.spliterator(), false)
                  .map(campo -> campo.path("campo").asText())
                  .toList())
          .contains(caso.campo());
    }
    assertThat(service.chamadas).isZero();
  }

  private CasoInvalido caso(String corpo, String campo) {
    return new CasoInvalido(corpo, campo);
  }

  private record CasoInvalido(String corpo, String campo) {}

  private static class ServicoContador extends AnaliseGeometricaService {
    private int chamadas;

    @Override
    public ResultadoCasoUsoAnaliseGeometrica executar(ComandoAnaliseGeometrica comando) {
      chamadas++;
      return null;
    }
  }
}
