package io.github.ralfdomingues.structify.api.usuario;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import io.github.ralfdomingues.structify.e2e.factory.DadosTesteApi;
import io.github.ralfdomingues.structify.service.cenario.CenarioService;
import io.github.ralfdomingues.structify.service.cenario.VersaoCenarioService;
import io.github.ralfdomingues.structify.service.usuario.UsuarioRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "structify.perfis-locais.enabled=true")
@AutoConfigureMockMvc
class CenarioLocalControllerIntegrationTest {
	@Autowired MockMvc mockMvc;
	@Autowired UsuarioRepository usuarios;
	@Autowired CenarioService cenarios;
	@Autowired VersaoCenarioService versoes;
	@Autowired ObjectMapper objectMapper;
	@Autowired JdbcTemplate jdbc;

	@Test
	void arquivaProjetoComVersaoSalva() throws Exception {
		UUID usuarioId = usuarios.saveAndFlush(new Usuario("Perfil para exclusão " + UUID.randomUUID())).getId();
		UUID cenarioId = cenarios.criar(usuarioId, "Projeto para exclusão").getId();
		try {
			var snapshot = objectMapper.valueToTree(DadosTesteApi.snapshot(4).get("snapshot"));
			UUID primeiraVersaoId = versoes.salvar(usuarioId, cenarioId, snapshot, null).getId();
			versoes.salvar(usuarioId, cenarioId, snapshot, primeiraVersaoId);
			mockMvc.perform(get("/api/perfis-locais/{usuarioId}/projetos/{cenarioId}/versoes/atual", usuarioId, cenarioId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.cenarioId").value(cenarioId.toString()))
				.andExpect(jsonPath("$.numeroVersao").value(2))
				.andExpect(jsonPath("$.versaoPaiId").value(primeiraVersaoId.toString()));
			mockMvc.perform(delete("/api/perfis-locais/{usuarioId}/projetos/{cenarioId}", usuarioId, cenarioId))
				.andExpect(status().isNoContent());
			mockMvc.perform(get("/api/perfis-locais/{usuarioId}/projetos/{cenarioId}/versoes/atual", usuarioId, cenarioId))
				.andExpect(status().isNotFound());
		} finally {
			jdbc.update("update cenarios set versao_atual_id = null where id = ?", cenarioId);
			jdbc.update("update versoes_cenario set versao_pai_id = null where cenario_id = ?", cenarioId);
			jdbc.update("delete from versoes_cenario where cenario_id = ?", cenarioId);
			jdbc.update("delete from cenarios where id = ?", cenarioId);
			jdbc.update("delete from usuarios where id = ?", usuarioId);
		}
	}

	@Test
	void permiteExclusaoDeProjetoPeloNavegador() throws Exception {
		mockMvc.perform(options("/api/perfis-locais/{usuarioId}/projetos/{cenarioId}", UUID.randomUUID(), UUID.randomUUID())
				.header("Origin", "http://localhost:4200")
				.header("Access-Control-Request-Method", "DELETE"))
			.andExpect(status().isOk())
			.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"))
			.andExpect(header().string("Access-Control-Allow-Methods", org.hamcrest.Matchers.containsString("DELETE")));
	}
}
