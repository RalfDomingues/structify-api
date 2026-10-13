package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.madeira.AnaliseCasaAraucaria;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import java.math.BigDecimal;
import java.util.List;

/** Dados de domínio necessários para executar uma análise geométrica. */
public record ComandoAnaliseGeometrica(
	BigDecimal comprimento,
	BigDecimal altura,
	BigDecimal espessura,
	String codigoMaterial,
	List<Abertura> aberturas,
	EntradaViga viga,
	EntradaPilar pilar,
	ConfiguracaoCasaAraucaria casaAraucaria
) {
	public ComandoAnaliseGeometrica {
		aberturas = aberturas == null ? List.of() : List.copyOf(aberturas);
	}

	public record ConfiguracaoCasaAraucaria(
		BigDecimal larguraPilar,
		AnaliseCasaAraucaria.EntradaPiso piso,
		BigDecimal cargaPisoCompartilhadoPermanente,
		BigDecimal cargaPisoCompartilhadoVariavel
	) { }
}
