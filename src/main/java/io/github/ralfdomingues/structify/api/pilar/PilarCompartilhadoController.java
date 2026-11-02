package io.github.ralfdomingues.structify.api.pilar;

import io.github.ralfdomingues.structify.dominio.pilar.ResultadoPilar;
import io.github.ralfdomingues.structify.service.pilar.PilarCompartilhadoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pilares-compartilhados")
public class PilarCompartilhadoController {
  private final PilarCompartilhadoService service;

  public PilarCompartilhadoController(PilarCompartilhadoService service) {
    this.service = service;
  }

  @PostMapping("/predimensionamento")
  public ResultadoPilar calcular(@Valid @RequestBody PilarCompartilhadoRequest request) {
    return service.calcular(request);
  }

  @PostMapping("/predimensionamento/lote")
  public List<ResultadoPilar> calcularLote(
      @Valid @RequestBody PilarCompartilhadoLoteRequest request) {
    return request.analises().stream().map(service::calcular).toList();
  }
}
