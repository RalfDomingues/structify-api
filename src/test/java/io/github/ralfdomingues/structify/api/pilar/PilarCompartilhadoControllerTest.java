package io.github.ralfdomingues.structify.api.pilar;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ralfdomingues.structify.service.pilar.PilarCompartilhadoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PilarCompartilhadoController.class)
class PilarCompartilhadoControllerTest {
	@Autowired private MockMvc mockMvc;
	@MockitoBean private PilarCompartilhadoService service;

	@Test
	void rejeitaAcaoNulaNaListaAntesDeChamarServico() throws Exception {
		mockMvc.perform(post("/api/pilares-compartilhados/predimensionamento")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"alturaLivre":2.8,"fck":25,"posicao":"CANTO","acoes":[null]}
					"""))
			.andExpect(status().isBadRequest());

		verifyNoInteractions(service);
	}

	@Test
	void rejeitaValorNegativoEPosicaoNaoSuportadaAntesDeChamarServico() throws Exception {
		String acaoNegativa = """
			{"alturaLivre":2.8,"fck":25,"posicao":"CANTO","acoes":[{"codigo":"LAJE",
			"descricao":"Reação da laje","valorCaracteristico":-1,"natureza":"VARIAVEL"}]}
			""";
		mockMvc.perform(post("/api/pilares-compartilhados/predimensionamento")
				.contentType(MediaType.APPLICATION_JSON).content(acaoNegativa))
			.andExpect(status().isBadRequest());

		String posicaoInvalida = """
			{"alturaLivre":2.8,"fck":25,"posicao":"CENTRO","acoes":[{"codigo":"LAJE",
			"descricao":"Reação da laje","valorCaracteristico":1,"natureza":"VARIAVEL"}]}
			""";
		mockMvc.perform(post("/api/pilares-compartilhados/predimensionamento")
				.contentType(MediaType.APPLICATION_JSON).content(posicaoInvalida))
			.andExpect(status().isBadRequest());

		verifyNoInteractions(service);
	}
}
