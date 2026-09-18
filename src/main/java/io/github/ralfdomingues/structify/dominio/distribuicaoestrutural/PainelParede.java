package io.github.ralfdomingues.structify.dominio.distribuicaoestrutural;

import io.github.ralfdomingues.structify.dominio.viga.ResultadoViga;
import java.math.BigDecimal;

public record PainelParede(
	int indice,
	BigDecimal inicio,
	BigDecimal fim,
	BigDecimal comprimento,
	ResultadoViga resultadoViga
) {
}
