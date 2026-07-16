package io.github.ralfdomingues.structify.dominio.estimativa;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.material.SistemaConstrutivo;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public class CalculadoraEstimativaMaterial {

	private static final BigDecimal CEM = new BigDecimal("100");
	private static final BigDecimal ESPACAMENTO_MONTANTES = new BigDecimal("0.60");
	private static final BigDecimal MODULO_TABUA = new BigDecimal("0.20");

	public EstimativaMaterial estimar(Parede parede, Material material) {
		if (material.sistemaConstrutivo() == SistemaConstrutivo.TABUA_E_MATA_JUNTA) {
			return estimarMadeira(parede.calcularArea(), parede.comprimento(), parede.altura(), material);
		}
		return estimar(parede.calcularVolume(), material);
	}

	public EstimativaMaterial estimarMadeira(
		BigDecimal areaLiquida,
		BigDecimal comprimento,
		BigDecimal altura,
		Material material
	) {
		BigDecimal fatorPerda = fatorPerda(material);
		BigDecimal areaTabuas = areaLiquida.multiply(fatorPerda).setScale(4, RoundingMode.HALF_UP);
		BigDecimal quantidadeMontantes = comprimento.divide(ESPACAMENTO_MONTANTES, 0, RoundingMode.CEILING).add(BigDecimal.ONE);
		BigDecimal metrosMontantes = quantidadeMontantes.multiply(altura).multiply(fatorPerda).setScale(2, RoundingMode.HALF_UP);
		BigDecimal metrosHorizontais = comprimento.multiply(new BigDecimal("2")).multiply(fatorPerda).setScale(2, RoundingMode.HALF_UP);
		BigDecimal quantidadeMataJuntas = comprimento.divide(MODULO_TABUA, 0, RoundingMode.CEILING).subtract(BigDecimal.ONE).max(BigDecimal.ZERO);
		BigDecimal metrosMataJuntas = quantidadeMataJuntas.multiply(altura).multiply(fatorPerda).setScale(2, RoundingMode.HALF_UP);

		return new EstimativaMaterial(
			material.codigo(),
			material.nome(),
			areaTabuas,
			material.unidadeEstimativa(),
			material.percentualPerda(),
			"área líquida de fechamento x (1 + percentual de perda)",
			List.of(
				new EstimativaComponente("Tábuas verticais de fechamento", areaTabuas, "m²", "área líquida x fator de perda"),
				new EstimativaComponente("Montantes verticais", metrosMontantes, "m lineares", quantidadeMontantes.toPlainString() + " montantes x altura x fator de perda; espaçamento preliminar de 0,60 m"),
				new EstimativaComponente("Peças horizontais inferior e superior", metrosHorizontais, "m lineares", "2 x comprimento x fator de perda"),
				new EstimativaComponente("Mata-juntas", metrosMataJuntas, "m lineares", quantidadeMataJuntas.toPlainString() + " juntas x altura x fator de perda; módulo preliminar de tábua de 0,20 m")
			)
		);
	}

	public EstimativaMaterial estimar(BigDecimal volume, Material material) {
		BigDecimal fatorPerda = fatorPerda(material);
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

	private BigDecimal fatorPerda(Material material) {
		return BigDecimal.ONE.add(material.percentualPerda().divide(CEM, 4, RoundingMode.HALF_UP));
	}
}
