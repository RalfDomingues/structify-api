package io.github.ralfdomingues.structify.dominio.distribuicaoestrutural;

import io.github.ralfdomingues.structify.dominio.pilar.ResultadoPilar;
import java.math.BigDecimal;
import java.util.List;

public record PilarDistribuido(
	int indice,
	BigDecimal posicaoLongitudinal,
	String classificacao,
	List<Integer> paineisConectados,
	ResultadoPilar resultadoPilar
) {
}
