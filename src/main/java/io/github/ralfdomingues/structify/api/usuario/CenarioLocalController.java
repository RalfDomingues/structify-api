package io.github.ralfdomingues.structify.api.usuario;

import io.github.ralfdomingues.structify.service.cenario.CenarioService;
import io.github.ralfdomingues.structify.service.cenario.VersaoCenarioService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/perfis-locais/{usuarioId}/projetos")
@ConditionalOnProperty(name = "structify.perfis-locais.enabled", havingValue = "true")
@Profile({"local", "test"})
public class CenarioLocalController {
  private final CenarioService service;
  private final VersaoCenarioService versoes;

  public CenarioLocalController(CenarioService service, VersaoCenarioService versoes) {
    this.service = service;
    this.versoes = versoes;
  }

  @GetMapping
  public List<CenarioResponse> listar(@PathVariable UUID usuarioId) {
    return service.listar(usuarioId).stream().map(CenarioResponse::de).toList();
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public CenarioResponse criar(
      @PathVariable UUID usuarioId, @Valid @RequestBody CenarioRequest request) {
    return CenarioResponse.de(service.criar(usuarioId, request.nome()));
  }

  @PutMapping("/{cenarioId}")
  public CenarioResponse renomear(
      @PathVariable UUID usuarioId,
      @PathVariable UUID cenarioId,
      @Valid @RequestBody CenarioRequest request) {
    return CenarioResponse.de(service.renomear(usuarioId, cenarioId, request.nome()));
  }

  @DeleteMapping("/{cenarioId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void excluir(@PathVariable UUID usuarioId, @PathVariable UUID cenarioId) {
    service.arquivar(usuarioId, cenarioId);
  }

  @PostMapping("/{cenarioId}/arquivar")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void arquivar(@PathVariable UUID usuarioId, @PathVariable UUID cenarioId) {
    service.arquivar(usuarioId, cenarioId);
  }

  @PostMapping("/{cenarioId}/versoes")
  @ResponseStatus(HttpStatus.CREATED)
  public VersaoCenarioResponse salvar(
      @PathVariable UUID usuarioId,
      @PathVariable UUID cenarioId,
      @Valid @RequestBody SalvarVersaoCenarioRequest request) {
    return VersaoCenarioResponse.de(
        versoes.salvar(usuarioId, cenarioId, request.snapshot(), request.versaoBaseId()));
  }

  @GetMapping("/{cenarioId}/versoes/atual")
  public VersaoCenarioResponse versaoAtual(
      @PathVariable UUID usuarioId, @PathVariable UUID cenarioId) {
    return VersaoCenarioResponse.de(versoes.atual(usuarioId, cenarioId));
  }

  @GetMapping("/{cenarioId}/versoes")
  public List<VersaoCenarioResponse> listarVersoes(
      @PathVariable UUID usuarioId, @PathVariable UUID cenarioId) {
    return versoes.listar(usuarioId, cenarioId).stream().map(VersaoCenarioResponse::de).toList();
  }

  @PutMapping("/{cenarioId}/versoes/{versaoId}/atual")
  public VersaoCenarioResponse selecionarVersao(
      @PathVariable UUID usuarioId, @PathVariable UUID cenarioId, @PathVariable UUID versaoId) {
    return VersaoCenarioResponse.de(versoes.selecionar(usuarioId, cenarioId, versaoId));
  }
}
