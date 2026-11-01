package io.github.ralfdomingues.structify.api.analisegeometrica;

import io.github.ralfdomingues.structify.service.analisegeometrica.AnaliseGeometricaService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analises-geometricas")
public class AnaliseGeometricaController {

  private final AnaliseGeometricaService analiseGeometricaService;
  private final MapeadorAnaliseGeometricaRequest mapeador = new MapeadorAnaliseGeometricaRequest();

  public AnaliseGeometricaController(AnaliseGeometricaService analiseGeometricaService) {
    this.analiseGeometricaService = analiseGeometricaService;
  }

  @PostMapping
  public AnaliseGeometricaResponse analisar(@Valid @RequestBody AnaliseGeometricaRequest request) {
    var casoUso = analiseGeometricaService.executar(mapeador.paraComando(request));
    var resultado = casoUso.analise();

    return new AnaliseGeometricaResponse(
        resultado.area(),
        resultado.volume(),
        resultado.areaBruta(),
        resultado.areaPortas(),
        resultado.areaJanelas(),
        resultado.areaAberturas(),
        resultado.areaLiquida(),
        resultado.memoriaCalculoAberturas(),
        resultado.estimativaMaterial(),
        resultado.resultadosRegrasTecnicas(),
        resultado.distribuicaoEstrutural(),
        resultado.avaliacaoConfiguracao(),
        resultado.elementosVao(),
        resultado.consolidacaoMateriais(),
        casoUso.casaAraucaria());
  }
}
