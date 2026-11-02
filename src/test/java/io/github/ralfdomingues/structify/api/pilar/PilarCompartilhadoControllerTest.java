package io.github.ralfdomingues.structify.api.pilar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ralfdomingues.structify.api.error.GlobalExceptionHandler;
import io.github.ralfdomingues.structify.dominio.pilar.ResultadoPilar;
import io.github.ralfdomingues.structify.service.pilar.PilarCompartilhadoService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class PilarCompartilhadoControllerTest {
  private final ServicoContador service = new ServicoContador();
  private final MockMvc mockMvc =
      MockMvcBuilders.standaloneSetup(new PilarCompartilhadoController(service))
          .setControllerAdvice(new GlobalExceptionHandler())
          .build();

  @Test
  void rejeitaAcaoNulaNaListaAntesDeChamarServico() throws Exception {
    mockMvc
        .perform(
            post("/api/pilares-compartilhados/predimensionamento")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{"alturaLivre":2.8,"fck":25,"posicao":"CANTO","acoes":[null]}
					"""))
        .andExpect(status().isBadRequest());
    assertThat(service.chamadas).isZero();
  }

  @Test
  void rejeitaValorNegativoEPosicaoNaoSuportadaAntesDeChamarServico() throws Exception {
    String acaoNegativa =
        """
			{"alturaLivre":2.8,"fck":25,"posicao":"CANTO","acoes":[{"codigo":"LAJE",
			"descricao":"Reação da laje","valorCaracteristico":-1,"natureza":"VARIAVEL"}]}
			""";
    mockMvc
        .perform(
            post("/api/pilares-compartilhados/predimensionamento")
                .contentType(MediaType.APPLICATION_JSON)
                .content(acaoNegativa))
        .andExpect(status().isBadRequest());

    String posicaoInvalida =
        """
			{"alturaLivre":2.8,"fck":25,"posicao":"CENTRO","acoes":[{"codigo":"LAJE",
			"descricao":"Reação da laje","valorCaracteristico":1,"natureza":"VARIAVEL"}]}
			""";
    mockMvc
        .perform(
            post("/api/pilares-compartilhados/predimensionamento")
                .contentType(MediaType.APPLICATION_JSON)
                .content(posicaoInvalida))
        .andExpect(status().isBadRequest());
    assertThat(service.chamadas).isZero();
  }

  @Test
  void rejeitaCadaGrupoDeConstraintDoRequestNaFronteiraHttp() throws Exception {
    String valido =
        """
			{"alturaLivre":2.8,"fck":25,"posicao":"CANTO","acoes":[{"codigo":"LAJE",
			"descricao":"Reação da laje","valorCaracteristico":1,"natureza":"VARIAVEL"}]}
			""";
    List<String> invalidos =
        List.of(
            valido.replace("\"alturaLivre\":2.8", "\"alturaLivre\":null"),
            valido.replace("\"alturaLivre\":2.8", "\"alturaLivre\":0"),
            valido.replace("\"fck\":25", "\"fck\":null"),
            valido.replace("\"fck\":25", "\"fck\":0"),
            valido.replace("\"posicao\":\"CANTO\"", "\"posicao\":\" \""),
            valido.replace("\"posicao\":\"CANTO\"", "\"posicao\":\"CENTRO\""),
            valido.replace(
                "\"acoes\":[{\"codigo\":\"LAJE\",\n\"descricao\":\"Reação da laje\",\"valorCaracteristico\":1,\"natureza\":\"VARIAVEL\"}]",
                "\"acoes\":[]"),
            valido.replace("\"codigo\":\"LAJE\"", "\"codigo\":\" \""),
            valido.replace("\"descricao\":\"Reação da laje\"", "\"descricao\":\" \""),
            valido.replace("\"valorCaracteristico\":1", "\"valorCaracteristico\":null"),
            valido.replace("\"natureza\":\"VARIAVEL\"", "\"natureza\":\"\""),
            valido.replace("\"natureza\":\"VARIAVEL\"", "\"natureza\":\"OUTRA\""));

    for (String corpo : invalidos) {
      mockMvc
          .perform(
              post("/api/pilares-compartilhados/predimensionamento")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(corpo))
          .andExpect(status().isBadRequest());
    }
    assertThat(service.chamadas).isZero();
  }

  @Test
  void permiteRequestValidoEEncaminhaAoServico() throws Exception {
    String valido =
        """
			{"alturaLivre":2.8,"fck":25,"posicao":"CANTO","acoes":[{"codigo":"LAJE",
			"descricao":"Reação da laje","valorCaracteristico":1,"natureza":"VARIAVEL"}]}
			""";

    mockMvc
        .perform(
            post("/api/pilares-compartilhados/predimensionamento")
                .contentType(MediaType.APPLICATION_JSON)
                .content(valido))
        .andExpect(status().isOk());
    assertThat(service.chamadas).isEqualTo(1);
  }

  @Test
  void calculaLoteDePilaresNaOrdemRecebida() throws Exception {
    String request =
        """
			{"analises":[
			 {"alturaLivre":2.8,"fck":25,"posicao":"CANTO","acoes":[{"codigo":"LAJE","descricao":"Reação da laje","valorCaracteristico":1,"natureza":"VARIAVEL"}]},
			 {"alturaLivre":3.0,"fck":30,"posicao":"INTERMEDIARIO","acoes":[{"codigo":"VIGA","descricao":"Reação da viga","valorCaracteristico":2,"natureza":"PERMANENTE"}]}
			]}
			""";

    mockMvc
        .perform(
            post("/api/pilares-compartilhados/predimensionamento/lote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
        .andExpect(status().isOk())
        .andExpect(
            org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath(
                "$", org.hamcrest.Matchers.hasSize(2)));
    assertThat(service.chamadas).isEqualTo(2);
  }

  private static class ServicoContador extends PilarCompartilhadoService {
    private int chamadas;

    @Override
    public ResultadoPilar calcular(PilarCompartilhadoRequest request) {
      chamadas++;
      return null;
    }
  }
}
