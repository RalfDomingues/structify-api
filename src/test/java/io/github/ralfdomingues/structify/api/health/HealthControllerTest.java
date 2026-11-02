package io.github.ralfdomingues.structify.api.health;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ralfdomingues.structify.config.CorsConfig;
import io.github.ralfdomingues.structify.config.LimiteUsoCalculosPorConta;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HealthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({CorsConfig.class, LimiteUsoCalculosPorConta.class})
@TestPropertySource(properties = {"structify.cors.allowed-origins[0]=http://frontend-local.test"})
class HealthControllerTest {

  private static final String ORIGEM_FRONTEND_LOCAL = "http://frontend-local.test";

  @Autowired private MockMvc mockMvc;

  @Test
  void deveRetornarHealthDaAplicacao() throws Exception {
    mockMvc
        .perform(get("/api/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"))
        .andExpect(jsonPath("$.aplicacao").value("structify-api"));
  }

  @Test
  void devePermitirHealthCheckAPartirDoFrontendLocal() throws Exception {
    mockMvc
        .perform(
            options("/api/health")
                .header(HttpHeaders.ORIGIN, ORIGEM_FRONTEND_LOCAL)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
        .andExpect(status().isOk())
        .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ORIGEM_FRONTEND_LOCAL));
  }
}
