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
		boolean madeira = "TABUA_E_MATA_JUNTA".equals(request.codigoMaterial());
		if (madeira && (request.viga() != null || request.pilar() != null)) {
			throw new io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException(
				"A Casa de Araucária não pode ser combinada com estrutura de concreto");
		}
		if (!madeira && request.estruturaMadeira() != null) {
			throw new io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException(
				"Estrutura de madeira exige o cenário Casa de Araucária");
		}
		var aberturas = request.aberturasNormalizadas()
				.stream()
				.map(AberturaRequest::paraDominio)
				.toList();
		ResultadoAnaliseGeometrica resultado;
		io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria casaAraucaria = null;
		if (request.estruturaMadeira() != null) {
			if (request.viga() != null || request.pilar() != null) {
				throw new io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException(
					"Escolha estrutura de madeira ou estrutura de concreto; não combine as duas na mesma análise");
			}
			resultado = analiseGeometricaService.analisar(request.comprimento(), request.altura(),
				request.espessura(), request.codigoMaterial(), aberturas);
			casaAraucaria = analiseGeometricaService.calcularCasaAraucaria(request.comprimento(),
				request.altura(), request.espessura(), request.codigoMaterial(), aberturas,
				request.estruturaMadeira().larguraPilar(), true, request.estruturaMadeira().pisoSuperior() == null
					? null : new io.github.ralfdomingues.structify.dominio.madeira.AnaliseCasaAraucaria.EntradaPiso(
						request.estruturaMadeira().pisoSuperior().profundidade(),
						request.estruturaMadeira().pisoSuperior().espessura(),
						request.estruturaMadeira().pisoSuperior().tipoUso(),
						request.estruturaMadeira().pisoSuperior().sobrecargaPersonalizada()));
			resultado = analiseGeometricaService.reconciliarCasaAraucaria(resultado,
				request.comprimento(), request.altura(), request.espessura(), casaAraucaria);
		} else if (request.viga() == null) {
			if (request.pilar() != null) {
				throw new io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException(
					"O pilar exige os dados completos da viga");
			}
			resultado = analiseGeometricaService.analisar(
				request.comprimento(), request.altura(), request.espessura(), request.codigoMaterial(), aberturas);
		} else {
			if (!request.viga().possuiDadosPrincipaisCompletos()) {
				String mensagem = request.viga().possuiDadosLaje()
					? "Para considerar a laje, informe a largura da viga"
					: "Complete os dados da viga: largura";
				throw new io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException(mensagem);
			}
			EntradaViga entradaViga = new EntradaViga(
				request.viga().largura(), request.viga().fck() == null ? java.math.BigDecimal.valueOf(25) : request.viga().fck(),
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
					request.pilar().alturaLivre(), null, request.pilar().menorDimensao())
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
			resultado.distribuicaoEstrutural(),
			resultado.avaliacaoConfiguracao(),
			resultado.elementosVao(),
			resultado.consolidacaoMateriais(),
			casaAraucaria
		);
	}
}
