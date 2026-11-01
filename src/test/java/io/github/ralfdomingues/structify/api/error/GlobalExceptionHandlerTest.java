package io.github.ralfdomingues.structify.api.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.material.MaterialNaoEncontradoException;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.nio.charset.StandardCharsets;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

  private final MockMvc mockMvc =
      MockMvcBuilders.standaloneSetup(new ValidationTestController())
          .setControllerAdvice(new GlobalExceptionHandler())
          .build();

  @Test
  void deveRetornarBadRequestParaViolacaoDeRestricao() throws Exception {
    mockMvc
        .perform(get("/teste-validacao").param("valor", "0"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.erro").value("Bad Request"))
        .andExpect(jsonPath("$.mensagem").value("Validação falhou"))
        .andExpect(jsonPath("$.campos[0].campo").value("validar.valor"))
        .andExpect(jsonPath("$.campos[0].mensagem").value("deve ser maior ou igual a 1"));
  }

  @Test
  void deveRetornarTodosOsFieldErrorsDeUmBodyInvalido() throws Exception {
    String resposta =
        mockMvc
            .perform(
                post("/teste-body")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"nome\":\"\",\"quantidade\":0}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.erro").value("Bad Request"))
            .andExpect(jsonPath("$.mensagem").value("Validação falhou"))
            .andExpect(jsonPath("$.campos.length()").value(2))
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);
    var campos = new ObjectMapper().readTree(resposta).path("campos");
    assertThat(
            StreamSupport.stream(campos.spliterator(), false)
                .map(campo -> campo.path("campo").asText())
                .toList())
        .containsExactlyInAnyOrder("nome", "quantidade");
    assertThat(
            StreamSupport.stream(campos.spliterator(), false)
                .map(campo -> campo.path("mensagem").asText())
                .toList())
        .allSatisfy(mensagem -> assertThat(mensagem).isNotBlank());
  }

  @Test
  void deveMapearExcecoesDeMaterialEGeometriaParaOContratoDeErroHttp() throws Exception {
    mockMvc
        .perform(get("/teste-material"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.erro").value("Bad Request"))
        .andExpect(jsonPath("$.mensagem").value("Material não reconhecido"))
        .andExpect(jsonPath("$.campos.length()").value(0));

    mockMvc
        .perform(get("/teste-analise-invalida"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.erro").value("Bad Request"))
        .andExpect(jsonPath("$.mensagem").value("Geometria de teste inválida"))
        .andExpect(jsonPath("$.campos.length()").value(0));
  }

  @RestController
  @Validated
  public static class ValidationTestController {
    private static final Validator VALIDATOR =
        Validation.buildDefaultValidatorFactory().getValidator();

    @GetMapping("/teste-validacao")
    void validar(
        @RequestParam @Min(value = 1, message = "deve ser maior ou igual a 1") Integer valor) {
      try {
        var metodo = getClass().getDeclaredMethod("validar", Integer.class);
        var violacoes =
            VALIDATOR.forExecutables().validateParameters(this, metodo, new Object[] {valor});
        if (!violacoes.isEmpty()) throw new ConstraintViolationException(violacoes);
      } catch (NoSuchMethodException erro) {
        throw new IllegalStateException(erro);
      }
    }

    @PostMapping("/teste-body")
    void validarBody(@Valid @RequestBody BodyTest body) {}

    @GetMapping("/teste-material")
    void materialNaoEncontrado() {
      throw new MaterialNaoEncontradoException("TESTE");
    }

    @GetMapping("/teste-analise-invalida")
    void analiseInvalida() {
      throw new AnaliseGeometricaInvalidaException("Geometria de teste inválida");
    }
  }

  public record BodyTest(@NotBlank String nome, @Positive int quantidade) {}
}
