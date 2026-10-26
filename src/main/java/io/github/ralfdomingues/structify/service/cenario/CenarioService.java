package io.github.ralfdomingues.structify.service.cenario;

import io.github.ralfdomingues.structify.dominio.cenario.Cenario;
import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import io.github.ralfdomingues.structify.service.usuario.UsuarioRepository;
import io.github.ralfdomingues.structify.service.usuario.NormalizadorNomeLocal;
import io.github.ralfdomingues.structify.service.comum.TradutorConflitoUnicidadeLocal;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@ConditionalOnProperty(name = "structify.perfis-locais.enabled", havingValue = "true")
public class CenarioService {
	private final CenarioRepository cenarios;
	private final LocalizadorAcessoCenario localizador;

	public CenarioService(CenarioRepository cenarios, UsuarioRepository usuarios) {
		this.cenarios = cenarios;
		this.localizador = new LocalizadorAcessoCenario(cenarios, usuarios);
	}

	@Transactional(readOnly = true)
	public List<Cenario> listar(UUID usuarioId) {
		validarUsuario(usuarioId);
		return cenarios.findByUsuario_IdAndArquivadoFalseOrderByNomeAsc(usuarioId);
	}

	@Transactional
	public Cenario criar(UUID usuarioId, String nome) {
		Usuario usuario = validarUsuario(usuarioId);
		String normalizado = normalizar(nome);
		validarNomeDisponivel(usuarioId, normalizado);
		return salvar(new Cenario(usuario, normalizado));
	}

	@Transactional
	public Cenario renomear(UUID usuarioId, UUID cenarioId, String nome) {
		Cenario cenario = obter(usuarioId, cenarioId);
		String normalizado = normalizar(nome);
		if (!cenario.getNome().equalsIgnoreCase(normalizado)) validarNomeDisponivel(usuarioId, normalizado);
		cenario.renomear(normalizado);
		return salvar(cenario);
	}

	@Transactional
	public void arquivar(UUID usuarioId, UUID cenarioId) {
		obter(usuarioId, cenarioId).arquivar();
	}

	private Usuario validarUsuario(UUID id) {
		return localizador.usuarioAtivo(id);
	}

	private Cenario obter(UUID usuarioId, UUID cenarioId) {
		localizador.usuarioAtivo(usuarioId);
		return localizador.cenarioAtivo(usuarioId, cenarioId);
	}

	private Cenario salvar(Cenario cenario) {
		return TradutorConflitoUnicidadeLocal.executar(() -> cenarios.saveAndFlush(cenario),
			"Já existe um projeto com esse nome neste perfil");
	}

	private void validarNomeDisponivel(UUID usuarioId, String nome) {
		if (cenarios.existsByUsuario_IdAndNomeIgnoreCaseAndArquivadoFalse(usuarioId, nome)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um projeto com esse nome neste perfil");
		}
	}

	private String normalizar(String nome) {
		return NormalizadorNomeLocal.normalizar(nome, 100,
			"O nome do projeto deve ter entre 1 e 100 caracteres");
	}
}
