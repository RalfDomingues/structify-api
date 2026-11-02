package io.github.ralfdomingues.structify;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "structify.perfis-locais.enabled=false")
@AutoConfigureMockMvc(addFilters = false)
class StructifyApiApplicationTests {
  @Autowired private MockMvc mockMvc;

  @Test
  void contextLoads() {}

  @Test
  void naoRegistraRotasLocaisQuandoDesativadas() throws Exception {
    mockMvc.perform(get("/api/perfis-locais")).andExpect(status().isNotFound());
  }
}
