package io.github.ralfdomingues.structify.dominio.estimativa;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class CalculadoraEstimativaMaterial {

	private static final BigDecimal CEM = new BigDecimal("100");

	public EstimativaMaterial estimar(Parede parede, Material material) {
		return estimar(parede.calcularVolume(), material);
	}

	public EstimativaMaterial estimar(BigDecimal volume, Material material) {
		BigDecimal fatorPerda = BigDecimal.ONE.add(material.percentualPerda().divide(CEM, 4, RoundingMode.HALF_UP));
		BigDecimal quantidade = volume.multiply(fatorPerda).setScale(4, RoundingMode.HALF_UP);

		return new EstimativaMaterial(
			material.codigo(),
			material.nome(),
			quantidade,
			material.unidadeEstimativa(),
			material.percentualPerda(),
			"volume da parede x (1 + percentual de perda)"
		);
	}
}
