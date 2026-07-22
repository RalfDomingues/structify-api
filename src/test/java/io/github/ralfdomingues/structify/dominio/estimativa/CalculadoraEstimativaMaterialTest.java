package io.github.ralfdomingues.structify.dominio.estimativa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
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
		assertThat(estimativa.componentes()).hasSize(5);
		assertThat(estimativa.componentes().get(1).quantidade()).isEqualByComparingTo("20");
		assertThat(estimativa.componentes().get(2).quantidade()).isEqualByComparingTo("26.40");
		assertThat(estimativa.componentes().get(3).quantidade()).isEqualByComparingTo("8.80");
		assertThat(estimativa.componentes().get(4).quantidade()).isEqualByComparingTo("59.40");
		assertThat(estimativa.memoriaCalculo()).contains("norte do Paraná", "Zani (2013)", "não dimensiona");
	}

	@ParameterizedTest
	@CsvSource({
		"BLOCO_CERAMICO, 5.00, false, 140, 0.0490, 87495",
		"BLOCO_CERAMICO, 6.00, false, 168, 0.0588, 87503",
		"BLOCO_CERAMICO, 5.00, true, 142, 0.0490, 87511",
		"BLOCO_CERAMICO, 6.00, true, 170, 0.0588, 87519",
		"BLOCO_CONCRETO, 5.00, false, 67, 0.0440, 87447",
		"BLOCO_CONCRETO, 6.00, false, 81, 0.0528, 87453",
		"BLOCO_CONCRETO, 5.00, true, 68, 0.0440, 87459",
		"BLOCO_CONCRETO, 6.00, true, 82, 0.0528, 87465"
	})
	void deveSelecionarComposicaoSinapiPorMaterialAreaEVaos(
		Material material,
		String area,
		boolean comVaos,
		String blocos,
		String argamassa,
		String codigoSinapi
	) {
		EstimativaMaterial estimativa = calculadora.estimarAlvenaria(
			new BigDecimal(area),
			new BigDecimal("0.09"),
			comVaos,
			material
		);

		assertThat(estimativa.quantidade()).isEqualByComparingTo(blocos);
		assertThat(estimativa.unidade()).isEqualTo("un");
		assertThat(estimativa.percentualPerda()).isEqualByComparingTo(BigDecimal.ZERO);
		assertThat(estimativa.componentes()).hasSize(2);
		assertThat(estimativa.componentes().get(1).quantidade()).isEqualByComparingTo(argamassa);
		assertThat(estimativa.memoriaCalculo()).contains(codigoSinapi);
		assertThat(estimativa.componentes().getFirst().memoriaCalculo()).contains("já considera perdas");
	}

	@Test
	void deveArredondarQuantidadeDeBlocosParaCima() {
		EstimativaMaterial estimativa = calculadora.estimarAlvenaria(
			new BigDecimal("1.00"),
			new BigDecimal("0.09"),
			false,
			Material.BLOCO_CERAMICO
		);

		assertThat(estimativa.quantidade()).isEqualByComparingTo("28");
		assertThat(estimativa.componentes().getFirst().memoriaCalculo()).contains("27.9300", "arredondado para cima");
	}

	@Test
	void deveRejeitarEspessuraIncompativelComBlocoControlado() {
		assertThatThrownBy(() -> calculadora.estimarAlvenaria(
			new BigDecimal("12.00"),
			new BigDecimal("0.13"),
			false,
			Material.BLOCO_CERAMICO
		))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class)
			.hasMessageContaining("bloco de 9 cm");
	}
}
