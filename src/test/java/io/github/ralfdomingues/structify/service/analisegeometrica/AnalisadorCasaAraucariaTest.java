package io.github.ralfdomingues.structify.service.analisegeometrica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class AnalisadorCasaAraucariaTest {
	private final AnalisadorCasaAraucaria analisador = new AnalisadorCasaAraucaria();

	@Test
	void calculaCasaAraucariaParaMaterialDeTabuas() {
		var resultado = analisador.analisar(bd("10"), bd("3"), bd("0.12"),
			Material.TABUA_E_MATA_JUNTA.codigo(), List.of(), bd("0.08"), true, null, null, null, List.of());

		assertEquals(2, resultado.paineis().size());
		assertEquals(3, resultado.inventarioEstrutura()
			.pecasDoTipo(io.github.ralfdomingues.structify.dominio.madeira.InventarioEstruturaMadeira.TipoPeca.PILAR).size());
	}

	@Test
	void rejeitaMaterialQueNaoSejaCasaAraucaria() {
		assertThrows(AnaliseGeometricaInvalidaException.class, () -> analisador.analisar(
			bd("6"), bd("3"), bd("0.12"), Material.BLOCO_CERAMICO.codigo(), List.of(),
			bd("0.08"), true, null, null, null, List.of()));
	}

	private BigDecimal bd(String valor) { return new BigDecimal(valor); }
}
