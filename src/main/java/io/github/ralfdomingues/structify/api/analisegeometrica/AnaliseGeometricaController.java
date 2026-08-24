package io.github.ralfdomingues.structify.api.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.service.analisegeometrica.AnaliseGeometricaService;
import jakarta.validation.Valid;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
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
		var aberturas = request.aberturasNormalizadas()
				.stream()
				.map(AberturaRequest::paraDominio)
				.toList();
		ResultadoAnaliseGeometrica resultado;
		if (request.viga() == null) {
			resultado = analiseGeometricaService.analisar(
				request.comprimento(), request.altura(), request.espessura(), request.codigoMaterial(), aberturas);
		} else {
			resultado = analiseGeometricaService.analisar(
				request.comprimento(), request.altura(), request.espessura(), request.codigoMaterial(), aberturas,
				new EntradaViga(
				request.viga().vao(), request.viga().largura(), request.viga().fck(),
				request.viga().cargaLajePorArea(), request.viga().areaInfluenciaLaje(),
				request.viga().espessuraLaje(), request.viga().tipoUsoLaje(),
				request.viga().sobrecargaPersonalizadaLaje(),
				request.viga().cargaAdicionalLinear(), request.viga().naturezaCargaAdicional()
			)
			);
		}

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
			resultado.resultadoViga()
		);
	}
}
