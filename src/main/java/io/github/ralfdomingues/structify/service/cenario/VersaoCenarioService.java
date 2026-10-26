package io.github.ralfdomingues.structify.service.cenario;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.ralfdomingues.structify.dominio.cenario.Cenario;
import io.github.ralfdomingues.structify.dominio.cenario.VersaoCenario;
import io.github.ralfdomingues.structify.service.usuario.UsuarioRepository;
import java.util.UUID;
import java.util.List;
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
	private final LocalizadorAcessoCenario localizador;
	private final GerenciadorComandosVersaoCenario gerenciadorComandos;

	public VersaoCenarioService(CenarioRepository cenarios, VersaoCenarioRepository versoes, UsuarioRepository usuarios,
		ValidadorSnapshotCenario validadorSnapshot) {
		this.cenarios = cenarios;
		this.versoes = versoes;
		this.localizador = new LocalizadorAcessoCenario(cenarios, usuarios);
		this.gerenciadorComandos = new GerenciadorComandosVersaoCenario(cenarios, versoes,
			this.localizador, validadorSnapshot);
	}

	@Transactional
	public VersaoCenario salvar(UUID usuarioId, UUID cenarioId, JsonNode snapshot, UUID versaoBaseId) {
		return gerenciadorComandos.salvar(usuarioId, cenarioId, snapshot, versaoBaseId);
	}

	@Transactional(readOnly = true)
	public VersaoCenario atual(UUID usuarioId, UUID cenarioId) {
		localizador.usuarioAtivo(usuarioId);
		Cenario cenario = localizador.cenarioAtivo(usuarioId, cenarioId);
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
		return gerenciadorComandos.selecionar(usuarioId, cenarioId, versaoId);
	}

	private Cenario obterCenario(UUID usuarioId, UUID cenarioId) {
		localizador.usuarioAtivo(usuarioId);
		return localizador.cenarioAtivo(usuarioId, cenarioId);
	}

}
