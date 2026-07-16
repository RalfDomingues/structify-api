package io.github.ralfdomingues.structify.dominio.estimativa;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CalculadoraEstimativaMaterialTest {

	private final CalculadoraEstimativaMaterial calculadora = new CalculadoraEstimativaMaterial();

	@Test
	void deveEstimarComponentesDaParedeDeTabuasEMataJuntas() {
		Parede parede = new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.10"));

		EstimativaMaterial estimativa = calculadora.estimar(parede, Material.TABUA_E_MATA_JUNTA);

		assertThat(estimativa.quantidade()).isEqualByComparingTo("13.2000");
		assertThat(estimativa.unidade()).isEqualTo("m²");
		assertThat(estimativa.componentes()).hasSize(4);
		assertThat(estimativa.componentes().get(1).quantidade()).isEqualByComparingTo("26.40");
		assertThat(estimativa.componentes().get(2).quantidade()).isEqualByComparingTo("8.80");
		assertThat(estimativa.componentes().get(3).quantidade()).isEqualByComparingTo("62.70");
	}

	@Test
	void deveCalcularEstimativaComPercentualDePerda() {
		Parede parede = new Parede(
			new BigDecimal("4.00"),
			new BigDecimal("3.00"),
			new BigDecimal("0.15")
		);

		EstimativaMaterial estimativa = calculadora.estimar(parede, Material.BLOCO_CERAMICO);

		assertThat(estimativa.codigoMaterial()).isEqualTo("BLOCO_CERAMICO");
		assertThat(estimativa.quantidade()).isEqualByComparingTo("1.9800");
		assertThat(estimativa.unidade()).isEqualTo("m³");
		assertThat(estimativa.percentualPerda()).isEqualByComparingTo("10.00");
	}

	@Test
	void deveAplicarPercentualDePerdaDoMaterialSelecionado() {
		Parede parede = new Parede(
			new BigDecimal("4.00"),
			new BigDecimal("3.00"),
			new BigDecimal("0.15")
		);

		EstimativaMaterial estimativa = calculadora.estimar(parede, Material.BLOCO_CONCRETO);

		assertThat(estimativa.codigoMaterial()).isEqualTo("BLOCO_CONCRETO");
		assertThat(estimativa.quantidade()).isEqualByComparingTo("1.9440");
		assertThat(estimativa.percentualPerda()).isEqualByComparingTo("8.00");
	}

	@Test
	void deveArredondarQuantidadeEstimativaNoLimiteDeQuatroCasasDecimais() {
		Parede parede = new Parede(
			new BigDecimal("1.00"),
			new BigDecimal("1.00"),
			new BigDecimal("1.23405")
		);

		EstimativaMaterial estimativa = calculadora.estimar(parede, Material.BLOCO_CERAMICO);

		assertThat(estimativa.quantidade()).isEqualByComparingTo("1.3575");
	}

	@ParameterizedTest
	@CsvSource({
		"0.0000, 0.0000",
		"1.0000, 1.1000",
		"2.5000, 2.7500"
	})
	void deveAplicarFatorMatematicoDeDezPorCentoAoVolume(
		String volume,
		String quantidadeEsperada
	) {
		EstimativaMaterial estimativa = calculadora.estimar(
			new BigDecimal(volume),
			Material.BLOCO_CERAMICO
		);

		assertThat(estimativa.quantidade()).isEqualByComparingTo(quantidadeEsperada);
	}

	@Test
	void deveManterEstimativaProporcionalAoVolume() {
		EstimativaMaterial estimativaUmMetroCubico = calculadora.estimar(
			new BigDecimal("1.0000"),
			Material.BLOCO_CONCRETO
		);
		EstimativaMaterial estimativaDoisMetrosCubicos = calculadora.estimar(
			new BigDecimal("2.0000"),
			Material.BLOCO_CONCRETO
		);

		assertThat(estimativaDoisMetrosCubicos.quantidade())
			.isEqualByComparingTo(
				estimativaUmMetroCubico.quantidade().multiply(new BigDecimal("2"))
			);
	}
}
