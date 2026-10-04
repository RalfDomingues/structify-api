package io.github.ralfdomingues.structify.api.usuario;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import io.github.ralfdomingues.structify.service.usuario.UsuarioService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(value = UsuarioLocalController.class, properties = "structify.perfis-locais.enabled=true")
class UsuarioLocalControllerTest {
	@Autowired MockMvc mockMvc;
	@MockitoBean UsuarioService service;

	@Test
	void listaPerfis() throws Exception {
		when(service.listar()).thenReturn(List.of(new Usuario("Ana")));
		mockMvc.perform(get("/api/perfis-locais"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].nome").value("Ana"));
	}

	@Test
	void criaPerfilEValidaNome() throws Exception {
		when(service.criar("Ana")).thenReturn(new Usuario("Ana"));
		mockMvc.perform(post("/api/perfis-locais").contentType(MediaType.APPLICATION_JSON)
			.content("{\"nome\":\"Ana\"}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.nome").value("Ana"));
		mockMvc.perform(post("/api/perfis-locais").contentType(MediaType.APPLICATION_JSON)
			.content("{\"nome\":\"  \"}"))
			.andExpect(status().isBadRequest());
	}
}
