package io.github.ralfdomingues.structify.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class LimiteCorpoRequisicaoE2ETest {
  @Autowired MockMvc mvc;

  @Test
  void rejeitaCorpoJsonAcimaDoLimiteGlobal() throws Exception {
    String corpo =
        "{\"comprimento\":4,\"altura\":3,\"espessura\":0.15,"
            + "\"codigoMaterial\":\"BLOCO_CERAMICO\"}"
            + " ".repeat(2_100_000);
    var resposta =
        mvc.perform(
                post("/api/analises-geometricas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(corpo.getBytes(StandardCharsets.UTF_8)))
            .andReturn()
            .getResponse();

    assertThat(resposta.getStatus()).isEqualTo(413);
    assertThat(resposta.getContentAsByteArray()).isEmpty();
  }
}
