package io.github.ralfdomingues.structify.api.usuario;

import io.github.ralfdomingues.structify.service.usuario.UsuarioService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/perfis-locais")
@ConditionalOnProperty(name = "structify.perfis-locais.enabled", havingValue = "true")
@Profile({"local", "test"})
public class UsuarioLocalController {

  private final UsuarioService service;

  public UsuarioLocalController(UsuarioService service) {
    this.service = service;
  }

  @GetMapping
  public List<UsuarioResponse> listar() {
    return service.listar().stream().map(UsuarioResponse::de).toList();
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public UsuarioResponse criar(@Valid @RequestBody UsuarioRequest request) {
    return UsuarioResponse.de(service.criar(request.nome()));
  }

  @PutMapping("/{id}")
  public UsuarioResponse renomear(
      @PathVariable UUID id, @Valid @RequestBody UsuarioRequest request) {
    return UsuarioResponse.de(service.renomear(id, request.nome()));
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void arquivar(@PathVariable UUID id) {
    service.arquivar(id);
  }
}
