package io.github.ralfdomingues.structify.api.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.service.analisegeometrica.AnaliseGeometricaService;
import jakarta.validation.Valid;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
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
			if (request.pilar() != null) {
				throw new io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException(
					"O pilar exige os dados completos da viga");
			}
			resultado = analiseGeometricaService.analisar(
				request.comprimento(), request.altura(), request.espessura(), request.codigoMaterial(), aberturas);
		} else {
			if (!request.viga().possuiDadosPrincipaisCompletos()) {
				String mensagem = request.viga().possuiDadosLaje()
					? "Para considerar a laje, informe os dados completos da viga: largura e classe do concreto"
					: "Complete os dados da viga: largura e classe do concreto";
				throw new io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException(mensagem);
			}
			EntradaViga entradaViga = new EntradaViga(
				request.viga().largura(), request.viga().fck(),
				request.viga().cargaLajePorArea(), request.viga().areaInfluenciaLaje(),
				request.viga().espessuraLaje(), request.viga().tipoUsoLaje(),
				request.viga().sobrecargaPersonalizadaLaje(),
				request.viga().cargaAdicionalLinear(), request.viga().naturezaCargaAdicional());
			if (request.pilar() == null) {
				resultado = analiseGeometricaService.analisar(
					request.comprimento(), request.altura(), request.espessura(), request.codigoMaterial(), aberturas,
					entradaViga);
			} else {
				resultado = analiseGeometricaService.analisar(
				request.comprimento(), request.altura(), request.espessura(), request.codigoMaterial(), aberturas,
				entradaViga, new EntradaPilar(
					request.pilar().alturaLivre(), request.pilar().posicao(), request.pilar().menorDimensao())
			);
			}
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
			resultado.resultadoViga(),
			resultado.resultadoPilar(),
			resultado.distribuicaoEstrutural(),
			resultado.avaliacaoConfiguracao(),
			resultado.elementosVao()
		);
	}
}
