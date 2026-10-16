package io.github.ralfdomingues.structify.dominio.madeira;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CalculadoraPisoMadeiraTest {
	private final CalculadoraPisoMadeira calculadora = new CalculadoraPisoMadeira();

	@Test
	void deveManterReacaoExternaNoExtremoFinalQuandoHaApoioIntermediario() {
		var resultado = calcular(List.of(new BigDecimal("2")));

		assertThat(resultado.barrotes()).hasSize(4).allSatisfy(barrote -> {
			assertThat(barrote.trechos()).hasSize(2);
			assertThat(barrote.reacaoApoioExterno()).isEqualByComparingTo(
				barrote.trechos().getLast().solicitacao().reacaoApoioB());
		});
		assertThat(resultado.posicoesApoios()).containsExactly(
			BigDecimal.ZERO, new BigDecimal("2"), new BigDecimal("4"));
	}

	@Test
	void deveConservarCargaEntreTodosOsApoiosComMultiplosTrechos() {
		var resultado = calcular(List.of(new BigDecimal("1"), new BigDecimal("3")));
		BigDecimal cargaAplicada = resultado.barrotes().stream()
			.flatMap(barrote -> barrote.trechos().stream())
			.map(trecho -> trecho.solicitacao().cargaTotal())
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal reacoes = resultado.reacoesPorApoio().stream()
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal reacaoApoioFinal = resultado.barrotes().stream()
			.map(CalculadoraPisoMadeira.Barrote::reacaoApoioExterno)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal reacaoApoiosIntermediariosEFrechal = resultado.reacoesPorApoio().stream()
			.reduce(BigDecimal.ZERO, BigDecimal::add).subtract(reacaoApoioFinal);

		assertThat(reacoes).isEqualByComparingTo(cargaAplicada);
		assertThat(reacaoApoiosIntermediariosEFrechal.add(reacaoApoioFinal))
			.isEqualByComparingTo(cargaAplicada);
		assertThat(resultado.pesoBarrotesTotal()).isEqualByComparingTo(
			resultado.volumeBarrotes().multiply(new BigDecimal("5.3955")));
	}

	@Test
	void deveRejeitarApoiosRepetidosOuForaDoVao() {
		assertThatThrownBy(() -> calcular(List.of(new BigDecimal("2"), new BigDecimal("2"))))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("crescentes e internos");
		assertThatThrownBy(() -> calcular(List.of(new BigDecimal("4"))))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("crescentes e internos");
	}

	private CalculadoraPisoMadeira.Resultado calcular(List<BigDecimal> apoios) {
		return calculadora.calcular(new BigDecimal("2"), new BigDecimal("4"),
			new BigDecimal("0.025"), "RESIDENCIAL_GERAL", null,
			List.of(BigDecimal.ZERO, new BigDecimal("2")), apoios);
	}
}
