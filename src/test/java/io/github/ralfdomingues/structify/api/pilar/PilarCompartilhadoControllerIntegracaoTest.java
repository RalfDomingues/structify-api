package io.github.ralfdomingues.structify.api.pilar;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ralfdomingues.structify.service.pilar.PilarCompartilhadoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PilarCompartilhadoController.class)
@Import(PilarCompartilhadoService.class)
class PilarCompartilhadoControllerIntegracaoTest {
	@Autowired private MockMvc mockMvc;

	@Test
	void atravessaHttpServicoEDominioEDevolvePreDimensionamentoDoPilar() throws Exception {
		mockMvc.perform(post("/api/pilares-compartilhados/predimensionamento")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"alturaLivre":2.8,"fck":25,"posicao":"INTERMEDIARIO","acoes":[
					 {"codigo":"PESO_PROPRIO_VIGA","descricao":"Peso da viga","valorCaracteristico":2,"natureza":"PERMANENTE"},
					 {"codigo":"LAJE_SOBRECARGA","descricao":"Sobrecarga da laje","valorCaracteristico":10,"natureza":"VARIAVEL"}]}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.codigoRegra").value("PILAR-GEO-001"))
			.andExpect(jsonPath("$.parcelasSolicitacao", org.hamcrest.Matchers.hasSize(3)))
			.andExpect(jsonPath("$.parcelasSolicitacao[0].coeficientePonderacao").value(1.35))
			.andExpect(jsonPath("$.parcelasSolicitacao[1].coeficientePonderacao").value(1.5))
			.andExpect(jsonPath("$.solicitacaoTotalDeCalculo").value(21.11145))
			.andExpect(jsonPath("$.estadoVerificacaoEstrutural").value("NAO_VERIFICADO"));
	}

	@Test
	void rejeitaClasseDeConcretoForaDoRecorteDaRegraPeloContratoHttp() throws Exception {
		mockMvc.perform(post("/api/pilares-compartilhados/predimensionamento")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"alturaLivre":2.8,"fck":15,"posicao":"CANTO","acoes":[
					 {"codigo":"LAJE","descricao":"Reação","valorCaracteristico":1,"natureza":"VARIAVEL"}]}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.mensagem").value(
				"PILAR-GEO-001 aceita classes de concreto C20 a C50, em intervalos de 5 MPa"));
	}
}
