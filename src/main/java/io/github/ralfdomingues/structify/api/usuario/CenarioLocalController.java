package io.github.ralfdomingues.structify.api.usuario;

import io.github.ralfdomingues.structify.service.cenario.CenarioService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/perfis-locais/{usuarioId}/projetos")
@ConditionalOnProperty(name = "structify.perfis-locais.enabled", havingValue = "true")
public class CenarioLocalController {
	private final CenarioService service;
	public CenarioLocalController(CenarioService service) { this.service = service; }

	@GetMapping public List<CenarioResponse> listar(@PathVariable UUID usuarioId) {
		return service.listar(usuarioId).stream().map(CenarioResponse::de).toList();
	}
	@PostMapping @ResponseStatus(HttpStatus.CREATED)
	public CenarioResponse criar(@PathVariable UUID usuarioId, @Valid @RequestBody CenarioRequest request) {
		return CenarioResponse.de(service.criar(usuarioId, request.nome()));
	}
	@PutMapping("/{cenarioId}")
	public CenarioResponse renomear(@PathVariable UUID usuarioId, @PathVariable UUID cenarioId, @Valid @RequestBody CenarioRequest request) {
		return CenarioResponse.de(service.renomear(usuarioId, cenarioId, request.nome()));
	}
	@PostMapping("/{cenarioId}/arquivar") @ResponseStatus(HttpStatus.NO_CONTENT)
	public void arquivar(@PathVariable UUID usuarioId, @PathVariable UUID cenarioId) { service.arquivar(usuarioId, cenarioId); }
}
