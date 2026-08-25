package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.estimativa.CalculadoraEstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.material.MaterialNaoEncontradoException;
import io.github.ralfdomingues.structify.dominio.regratecnica.RegraCargaLinearParede;
import java.math.BigDecimal;
import java.util.List;
import io.github.ralfdomingues.structify.dominio.viga.CalculadoraVigaBiapoiada;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import io.github.ralfdomingues.structify.dominio.viga.ResultadoViga;
import io.github.ralfdomingues.structify.dominio.pilar.CalculadoraPilarConcreto;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.pilar.ResultadoPilar;
import org.springframework.stereotype.Service;

@Service
public class AnaliseGeometricaService {

	private final CalculadoraEstimativaMaterial calculadoraEstimativaMaterial = new CalculadoraEstimativaMaterial();
	private final RegraCargaLinearParede regraCargaLinearParede = new RegraCargaLinearParede();
	private final CalculadoraVigaBiapoiada calculadoraViga = new CalculadoraVigaBiapoiada();
	private final CalculadoraPilarConcreto calculadoraPilar = new CalculadoraPilarConcreto();

	public ResultadoAnaliseGeometrica analisar(
		BigDecimal comprimento,
		BigDecimal altura,
		BigDecimal espessura,
		String codigoMaterial
	) {
		return analisar(comprimento, altura, espessura, codigoMaterial, List.of());
	}

	public ResultadoAnaliseGeometrica analisar(
		BigDecimal comprimento,
		BigDecimal altura,
		BigDecimal espessura,
		String codigoMaterial,
		List<Abertura> aberturas
	) {
		return analisar(comprimento, altura, espessura, codigoMaterial, aberturas, null, null);
	}

	public ResultadoAnaliseGeometrica analisar(
		BigDecimal comprimento, BigDecimal altura, BigDecimal espessura, String codigoMaterial,
		List<Abertura> aberturas, EntradaViga entradaViga
	) {
		return analisar(comprimento, altura, espessura, codigoMaterial, aberturas, entradaViga, null);
	}

	public ResultadoAnaliseGeometrica analisar(
		BigDecimal comprimento, BigDecimal altura, BigDecimal espessura, String codigoMaterial,
		List<Abertura> aberturas, EntradaViga entradaViga, EntradaPilar entradaPilar
	) {
		Parede parede = new Parede(comprimento, altura, espessura);
		parede.validarEncaixeAberturas(aberturas);
		Material material = Material.buscarPorCodigo(codigoMaterial)
			.orElseThrow(() -> new MaterialNaoEncontradoException(codigoMaterial));
		BigDecimal areaBruta = parede.calcularArea();
		BigDecimal areaPortas = parede.calcularAreaPortas(aberturas);
		BigDecimal areaJanelas = parede.calcularAreaJanelas(aberturas);
		BigDecimal areaAberturas = parede.calcularAreaAberturas(aberturas);
		BigDecimal areaLiquida = parede.calcularAreaLiquida(aberturas);

		if (areaLiquida.compareTo(BigDecimal.ZERO) < 0) {
			throw new AnaliseGeometricaInvalidaException("A área total de aberturas não pode ser maior que a área da parede");
		}

		BigDecimal volumeLiquido = parede.calcularVolumeLiquido(aberturas);
		EstimativaMaterial estimativaMaterial = material.sistemaConstrutivo() == io.github.ralfdomingues.structify.dominio.material.SistemaConstrutivo.TABUA_E_MATA_JUNTA
			? calculadoraEstimativaMaterial.estimarMadeira(parede, aberturas, material)
			: calculadoraEstimativaMaterial.estimarAlvenaria(areaLiquida, espessura, !aberturas.isEmpty(), material);

		List<io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica> resultadosRegras =
			List.of(regraCargaLinearParede.avaliar(parede, material, aberturas));
		ResultadoViga resultadoViga = entradaViga == null || resultadosRegras.getFirst().valor() == null
			? null
			: calculadoraViga.calcular(entradaViga, resultadosRegras.getFirst().valor());
		if (entradaPilar != null && resultadoViga == null) {
			throw new AnaliseGeometricaInvalidaException("O pilar exige uma viga calculada para fornecer sua reação de apoio");
		}
		ResultadoPilar resultadoPilar = entradaPilar == null ? null : calculadoraPilar.calcular(entradaPilar, resultadoViga);

		return new ResultadoAnaliseGeometrica(
			areaBruta,
			volumeLiquido,
			areaBruta,
			areaPortas,
			areaJanelas,
			areaAberturas,
			areaLiquida,
			"área total de aberturas = largura x altura x quantidade; área líquida = área bruta - área total de aberturas",
			estimativaMaterial,
			resultadosRegras,
			resultadoViga,
			resultadoPilar
		);
	}
}
