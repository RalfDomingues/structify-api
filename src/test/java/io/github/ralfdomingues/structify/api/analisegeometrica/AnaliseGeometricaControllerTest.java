package io.github.ralfdomingues.structify.api.analisegeometrica;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.service.analisegeometrica.AnaliseGeometricaService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AnaliseGeometricaController.class)
class AnaliseGeometricaControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AnaliseGeometricaService analiseGeometricaService;

	@Test
	void deveRetornarAnaliseGeometricaQuandoRequestForValido() throws Exception {
		when(analiseGeometricaService.analisar(
			eq(new BigDecimal("4.00")),
			eq(new BigDecimal("3.00")),
			eq(new BigDecimal("0.15"))
		)).thenReturn(new ResultadoAnaliseGeometrica(
			new BigDecimal("12.00"),
			new BigDecimal("1.80")
		));

		mockMvc.perform(post("/api/analises-geometricas")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "comprimento": 4.00,
					  "altura": 3.00,
					  "espessura": 0.15
					}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.area").value(12.00))
			.andExpect(jsonPath("$.volume").value(1.80));
	}

	@Test
	void deveRetornarErroQuandoComprimentoNaoForInformado() throws Exception {
		mockMvc.perform(post("/api/analises-geometricas")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "altura": 3.00,
					  "espessura": 0.15
					}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.campos[0].campo").value("comprimento"))
			.andExpect(jsonPath("$.campos[0].mensagem").value("comprimento e obrigatorio"));

		verifyNoInteractions(analiseGeometricaService);
	}

	@Test
	void deveRetornarErroQuandoAlturaNaoForInformada() throws Exception {
		mockMvc.perform(post("/api/analises-geometricas")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "comprimento": 4.00,
					  "espessura": 0.15
					}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.campos[0].campo").value("altura"))
			.andExpect(jsonPath("$.campos[0].mensagem").value("altura e obrigatoria"));

		verifyNoInteractions(analiseGeometricaService);
	}

	@Test
	void deveRetornarErroQuandoEspessuraNaoForInformada() throws Exception {
		mockMvc.perform(post("/api/analises-geometricas")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "comprimento": 4.00,
					  "altura": 3.00
					}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.campos[0].campo").value("espessura"))
			.andExpect(jsonPath("$.campos[0].mensagem").value("espessura e obrigatoria"));

		verifyNoInteractions(analiseGeometricaService);
	}

	@Test
	void deveRetornarErroQuandoComprimentoForMenorOuIgualAZero() throws Exception {
		mockMvc.perform(post("/api/analises-geometricas")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "comprimento": 0,
					  "altura": 3.00,
					  "espessura": 0.15
					}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.campos[0].campo").value("comprimento"))
			.andExpect(jsonPath("$.campos[0].mensagem").value("comprimento deve ser maior que zero"));

		verifyNoInteractions(analiseGeometricaService);
	}

	@Test
	void deveRetornarErroQuandoAlturaForMenorOuIgualAZero() throws Exception {
		mockMvc.perform(post("/api/analises-geometricas")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "comprimento": 4.00,
					  "altura": 0,
					  "espessura": 0.15
					}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.campos[0].campo").value("altura"))
			.andExpect(jsonPath("$.campos[0].mensagem").value("altura deve ser maior que zero"));

		verifyNoInteractions(analiseGeometricaService);
	}

	@Test
	void deveRetornarErroQuandoEspessuraForMenorOuIgualAZero() throws Exception {
		mockMvc.perform(post("/api/analises-geometricas")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "comprimento": 4.00,
					  "altura": 3.00,
					  "espessura": 0
					}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.campos[0].campo").value("espessura"))
			.andExpect(jsonPath("$.campos[0].mensagem").value("espessura deve ser maior que zero"));

		verifyNoInteractions(analiseGeometricaService);
	}
}
