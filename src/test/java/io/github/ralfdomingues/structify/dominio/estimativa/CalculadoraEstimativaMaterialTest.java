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

		assertThat(estimativa.quantidade()).isEqualByComparingTo("12.0000");
		assertThat(estimativa.unidade()).isEqualTo("m²");
		assertThat(estimativa.componentes()).hasSize(5);
		assertThat(estimativa.componentes().get(1).quantidade()).isEqualByComparingTo("19");
		assertThat(estimativa.componentes().get(2).quantidade()).isEqualByComparingTo("8");
		assertThat(estimativa.componentes().get(3).quantidade()).isEqualByComparingTo("2");
		assertThat(estimativa.componentes().get(4).quantidade()).isEqualByComparingTo("36");
		assertThat(estimativa.componentes().subList(2, 5)).allSatisfy(componente ->
			assertThat(componente.unidade()).isEqualTo("un")
		);
		assertThat(estimativa.memoriaCalculo()).contains("norte do Paraná", "Zani (2013)", "não dimensiona");
		assertThat(estimativa.percentualPerda()).isEqualByComparingTo(BigDecimal.ZERO);
		assertThat(estimativa.componentes()).allSatisfy(componente -> {
			assertThat(componente.metodoPerda()).isEqualTo("NENHUMA_PERDA_CONSIDERADA");
			assertThat(componente.percentualPerda()).isNull();
		});
	}

	@ParameterizedTest
	@CsvSource({
		"BLOCO_CERAMICO, 5.00, false, 140, 49.0, 87495",
		"BLOCO_CERAMICO, 6.00, false, 168, 58.8, 87503",
		"BLOCO_CERAMICO, 5.00, true, 142, 49.0, 87511",
		"BLOCO_CERAMICO, 6.00, true, 170, 58.8, 87519",
		"BLOCO_CONCRETO, 5.00, false, 67, 44.0, 87447",
		"BLOCO_CONCRETO, 6.00, false, 81, 52.8, 87453",
		"BLOCO_CONCRETO, 5.00, true, 68, 44.0, 87459",
		"BLOCO_CONCRETO, 6.00, true, 82, 52.8, 87465"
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
		assertThat(estimativa.componentes().get(1).unidade()).isEqualTo("L");
		assertThat(estimativa.componentes().get(1).memoriaCalculo()).contains("m³ totais", "cimento, cal e areia");
		assertThat(estimativa.memoriaCalculo()).contains(codigoSinapi);
		assertThat(estimativa.componentes().getFirst().memoriaCalculo()).contains("já considera perdas");
		assertThat(estimativa.componentes().getFirst().metodoPerda()).isEqualTo("PERDA_INCORPORADA_NO_COEFICIENTE");
		assertThat(estimativa.componentes().getFirst().percentualPerda()).isNull();
		assertThat(estimativa.componentes().get(1).metodoPerda()).isEqualTo("INFORMACAO_DESCONHECIDA");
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
	void deveCalcularEquivalenciaDoProdutoSemOcultarQuantitativoPorDivergenciaDeEspessura() {
		EstimativaMaterial estimativa = calculadora.estimarAlvenaria(
			new BigDecimal("12.00"),
			new BigDecimal("0.13"),
			false,
			Material.BLOCO_CERAMICO
		);

		assertThat(estimativa.aplicavel()).isTrue();
		assertThat(estimativa.quantidade()).isEqualByComparingTo("336");
		assertThat(estimativa.componentes()).hasSize(2);
		assertThat(estimativa.aviso()).contains("Estimativa teórica", "9 cm", "0.13 m", "não presume parede dupla");
	}
}
