package io.github.ralfdomingues.structify.dominio.estimativa;

import java.math.BigDecimal;
import java.util.List;

public record EstimativaMaterial(
	String codigoMaterial,
	String nomeMaterial,
	BigDecimal quantidade,
	String unidade,
	BigDecimal percentualPerda,
	String memoriaCalculo,
	List<EstimativaComponente> componentes
) {
	public EstimativaMaterial(
		String codigoMaterial,
		String nomeMaterial,
		BigDecimal quantidade,
		String unidade,
		BigDecimal percentualPerda,
		String memoriaCalculo
	) {
		this(codigoMaterial, nomeMaterial, quantidade, unidade, percentualPerda, memoriaCalculo, List.of());
	}
}
