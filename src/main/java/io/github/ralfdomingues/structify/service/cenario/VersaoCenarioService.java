package io.github.ralfdomingues.structify.service.cenario;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.ralfdomingues.structify.dominio.cenario.Cenario;
import io.github.ralfdomingues.structify.dominio.cenario.VersaoCenario;
import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import io.github.ralfdomingues.structify.service.usuario.UsuarioRepository;
import java.util.UUID;
import java.util.List;
import java.util.Objects;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@ConditionalOnProperty(name = "structify.perfis-locais.enabled", havingValue = "true")
public class VersaoCenarioService {
	private final CenarioRepository cenarios;
	private final VersaoCenarioRepository versoes;
	private final UsuarioRepository usuarios;
	private final ValidadorSnapshotCenario validadorSnapshot;

	public VersaoCenarioService(CenarioRepository cenarios, VersaoCenarioRepository versoes, UsuarioRepository usuarios,
		ValidadorSnapshotCenario validadorSnapshot) {
		this.cenarios = cenarios;
		this.versoes = versoes;
		this.usuarios = usuarios;
		this.validadorSnapshot = validadorSnapshot;
	}

	@Transactional
	public VersaoCenario salvar(UUID usuarioId, UUID cenarioId, JsonNode snapshot, UUID versaoBaseId) {
		Usuario usuario = usuarios.findByIdAndArquivadoFalse(usuarioId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil não encontrado"));
		validadorSnapshot.validar(snapshot);
		Cenario cenario = cenarios.bloquearAtivoDoPerfil(usuarioId, cenarioId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Projeto não encontrado"));
		UUID versaoAtualId = cenario.getVersaoAtual() == null ? null : cenario.getVersaoAtual().getId();
		if (!Objects.equals(versaoAtualId, versaoBaseId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
				"O projeto foi salvo em outra versão. Reabra o projeto antes de salvar novamente");
		}
		VersaoCenario versao = versoes.saveAndFlush(new VersaoCenario(
			cenario, cenario.getVersaoAtual(), usuario, snapshot.path("schemaVersion").intValue(), snapshot.deepCopy()));
		cenario.registrarVersao(versao);
		cenarios.saveAndFlush(cenario);
		return versao;
	}

	@Transactional(readOnly = true)
	public VersaoCenario atual(UUID usuarioId, UUID cenarioId) {
		usuarios.findByIdAndArquivadoFalse(usuarioId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil não encontrado"));
		Cenario cenario = cenarios.findByIdAndUsuario_IdAndArquivadoFalse(cenarioId, usuarioId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Projeto não encontrado"));
		if (cenario.getVersaoAtual() == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "O projeto ainda não foi salvo");
		}
		return versoes.findById(cenario.getVersaoAtual().getId())
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Versão atual não encontrada"));
	}

	@Transactional(readOnly = true)
	public List<VersaoCenario> listar(UUID usuarioId, UUID cenarioId) {
		obterCenario(usuarioId, cenarioId);
		return versoes.findByCenario_IdOrderByNumeroVersaoAsc(cenarioId);
	}

	@Transactional
	public VersaoCenario selecionar(UUID usuarioId, UUID cenarioId, UUID versaoId) {
		Cenario cenario = cenarios.bloquearAtivoDoPerfil(usuarioId, cenarioId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Projeto não encontrado"));
		VersaoCenario versao = versoes.findById(versaoId)
			.filter(v -> v.getCenarioId().equals(cenarioId))
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Versão não encontrada"));
		cenario.registrarVersaoSelecionada(versao);
		return versao;
	}

	private Cenario obterCenario(UUID usuarioId, UUID cenarioId) {
		usuarios.findByIdAndArquivadoFalse(usuarioId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil não encontrado"));
		return cenarios.findByIdAndUsuario_IdAndArquivadoFalse(cenarioId, usuarioId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Projeto não encontrado"));
	}

}
