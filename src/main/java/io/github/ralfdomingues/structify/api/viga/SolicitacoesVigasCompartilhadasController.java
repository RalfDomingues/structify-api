package io.github.ralfdomingues.structify.api.viga;

import io.github.ralfdomingues.structify.service.viga.SolicitacoesVigasCompartilhadasService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/vigas-compartilhadas/solicitacoes")
public class SolicitacoesVigasCompartilhadasController {
  private final SolicitacoesVigasCompartilhadasService service;

  public SolicitacoesVigasCompartilhadasController(SolicitacoesVigasCompartilhadasService service) {
    this.service = service;
  }

  @PostMapping
  public SolicitacoesVigasCompartilhadasResponse calcular(
      @Valid @RequestBody SolicitacoesVigasCompartilhadasRequest request) {
    return service.calcular(request);
  }
}
