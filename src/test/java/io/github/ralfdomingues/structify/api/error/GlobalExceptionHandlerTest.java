package io.github.ralfdomingues.structify.api.error;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.constraints.Min;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest
@AutoConfigureMockMvc
@Import({GlobalExceptionHandler.class, GlobalExceptionHandlerTest.ValidationTestController.class})
class GlobalExceptionHandlerTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void deveRetornarBadRequestParaViolacaoDeRestricao() throws Exception {
		mockMvc.perform(get("/teste-validacao").param("valor", "0"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.status").value(400))
			.andExpect(jsonPath("$.erro").value("Bad Request"))
			.andExpect(jsonPath("$.mensagem").value("Validacao falhou"))
			.andExpect(jsonPath("$.campos[0].mensagem").value("deve ser maior ou igual a 1"));
	}

	@RestController
	@Validated
	public static class ValidationTestController {

		@GetMapping("/teste-validacao")
		void validar(@RequestParam @Min(value = 1, message = "deve ser maior ou igual a 1") Integer valor) {
		}
	}
}
