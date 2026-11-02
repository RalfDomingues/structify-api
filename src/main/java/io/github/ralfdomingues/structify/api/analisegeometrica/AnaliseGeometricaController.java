package io.github.ralfdomingues.structify.api.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.material.MaterialNaoEncontradoException;
import io.github.ralfdomingues.structify.service.analisegeometrica.AnaliseGeometricaService;
import io.github.ralfdomingues.structify.service.analisegeometrica.ResultadoCasoUsoAnaliseGeometrica;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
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
    return paraResposta(casoUso);
  }

  @PostMapping("/lote")
  public AnaliseGeometricaLoteResponse analisarLote(
      @Valid @RequestBody AnaliseGeometricaLoteRequest request) {
    var resultados =
        request.analises().stream()
            .map(
                analise -> {
                  try {
                    var casoUso = analiseGeometricaService.executar(mapeador.paraComando(analise));
                    return new AnaliseGeometricaLoteResponse.Item(
                        HttpStatus.OK.value(), null, paraResposta(casoUso), List.of());
                  } catch (AnaliseGeometricaInvalidaException exception) {
                    return new AnaliseGeometricaLoteResponse.Item(
                        HttpStatus.BAD_REQUEST.value(), exception.getMessage(), null, List.of());
                  } catch (MaterialNaoEncontradoException exception) {
                    return new AnaliseGeometricaLoteResponse.Item(
                        HttpStatus.BAD_REQUEST.value(),
                        "Material não reconhecido",
                        null,
                        List.of());
                  }
                })
            .toList();
    return new AnaliseGeometricaLoteResponse(resultados);
  }

  static AnaliseGeometricaResponse paraResposta(ResultadoCasoUsoAnaliseGeometrica casoUso) {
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
