package io.github.ralfdomingues.structify.api.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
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

	public AnaliseGeometricaController(AnaliseGeometricaService analiseGeometricaService) {
		this.analiseGeometricaService = analiseGeometricaService;
	}

	@PostMapping
	public AnaliseGeometricaResponse analisar(@Valid @RequestBody AnaliseGeometricaRequest request) {
		ResultadoAnaliseGeometrica resultado = analiseGeometricaService.analisar(
			request.comprimento(),
			request.altura(),
			request.espessura(),
			request.codigoMaterial(),
			request.aberturasNormalizadas()
				.stream()
				.map(AberturaRequest::paraDominio)
				.toList()
		);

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
			resultado.resultadosRegrasTecnicas()
		);
	}
}
