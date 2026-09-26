package io.github.ralfdomingues.structify.service.analisegeometrica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class AnalisadorAlvenariaTest {
	private final AnalisadorAlvenaria analisador = new AnalisadorAlvenaria();

	@Test
	void calculaEstimativaDeAlvenariaSemVaos() {
		var resultado = analisador.analisar(new Parede(bd("4"), bd("3"), bd("0.09")),
			List.of(), Material.BLOCO_CERAMICO, bd("12"), bd("0.09"));

		assertEquals(0, resultado.elementos().size());
		assertEquals("un", resultado.estimativa().unidade());
		assertFalse(resultado.estimativa().componentes().isEmpty());
	}

	private BigDecimal bd(String valor) { return new BigDecimal(valor); }
}
