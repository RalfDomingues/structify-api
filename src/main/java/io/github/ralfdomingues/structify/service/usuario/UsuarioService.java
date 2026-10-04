package io.github.ralfdomingues.structify.service.usuario;

import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@ConditionalOnProperty(name = "structify.perfis-locais.enabled", havingValue = "true")
public class UsuarioService {

	private final UsuarioRepository repository;

	public UsuarioService(UsuarioRepository repository) {
		this.repository = repository;
	}

	@Transactional(readOnly = true)
	public List<Usuario> listar() {
		return repository.findAllByArquivadoFalseOrderByNomeAsc();
	}

	@Transactional
	public Usuario criar(String nome) {
		String normalizado = normalizar(nome);
		validarNomeDisponivel(normalizado);
		try {
			return repository.saveAndFlush(new Usuario(normalizado));
		} catch (DataIntegrityViolationException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um perfil com esse nome", exception);
		}
	}

	@Transactional
	public Usuario renomear(UUID id, String nome) {
		Usuario usuario = obterAtivo(id);
		String normalizado = normalizar(nome);
		if (usuario.getNome().equals(normalizado)) return usuario;
		if (!usuario.getNome().equalsIgnoreCase(normalizado)) validarNomeDisponivel(normalizado);
		usuario.renomear(normalizado);
		try {
			return repository.saveAndFlush(usuario);
		} catch (DataIntegrityViolationException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um perfil com esse nome", exception);
		}
	}

	@Transactional
	public void arquivar(UUID id) {
		obterAtivo(id).arquivar();
	}

	private Usuario obterAtivo(UUID id) {
		return repository.findByIdAndArquivadoFalse(id)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil não encontrado"));
	}

	private String normalizar(String nome) {
		if (nome == null || nome.trim().isEmpty() || nome.trim().length() > 80) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O nome do perfil deve ter entre 1 e 80 caracteres");
		}
		return nome.trim();
	}

	private void validarNomeDisponivel(String nome) {
		if (repository.existsByNomeIgnoreCaseAndArquivadoFalse(nome)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um perfil com esse nome");
		}
	}
}
