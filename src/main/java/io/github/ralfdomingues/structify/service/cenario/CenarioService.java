package io.github.ralfdomingues.structify.service.cenario;

import io.github.ralfdomingues.structify.dominio.cenario.Cenario;
import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import io.github.ralfdomingues.structify.service.usuario.UsuarioRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@ConditionalOnProperty(name = "structify.perfis-locais.enabled", havingValue = "true")
public class CenarioService {
	private final CenarioRepository cenarios;
	private final UsuarioRepository usuarios;

	public CenarioService(CenarioRepository cenarios, UsuarioRepository usuarios) {
		this.cenarios = cenarios;
		this.usuarios = usuarios;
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
		return usuarios.findByIdAndArquivadoFalse(id)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil não encontrado"));
	}

	private Cenario obter(UUID usuarioId, UUID cenarioId) {
		validarUsuario(usuarioId);
		return cenarios.findByIdAndUsuario_IdAndArquivadoFalse(cenarioId, usuarioId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Projeto não encontrado"));
	}

	private Cenario salvar(Cenario cenario) {
		try {
			return cenarios.saveAndFlush(cenario);
		} catch (DataIntegrityViolationException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um projeto com esse nome neste perfil", exception);
		}
	}

	private void validarNomeDisponivel(UUID usuarioId, String nome) {
		if (cenarios.existsByUsuario_IdAndNomeIgnoreCaseAndArquivadoFalse(usuarioId, nome)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um projeto com esse nome neste perfil");
		}
	}

	private String normalizar(String nome) {
		if (nome == null || nome.trim().isEmpty() || nome.trim().length() > 100) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O nome do projeto deve ter entre 1 e 100 caracteres");
		}
		return nome.trim();
	}
}
