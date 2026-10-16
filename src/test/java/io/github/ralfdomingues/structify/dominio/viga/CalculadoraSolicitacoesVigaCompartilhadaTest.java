package io.github.ralfdomingues.structify.dominio.viga;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CalculadoraSolicitacoesVigaCompartilhadaTest {
	private final CalculadoraSolicitacoesVigaCompartilhada calculadora =
		new CalculadoraSolicitacoesVigaCompartilhada();

	@Test
	void deveCalcularReacoesEMomentoDeCargaUniforme() {
		var resultado = calcular("4", List.of(trecho("0", "4", "10", "10", "0", "0"))).total();

		assertThat(resultado.cargaTotal()).isEqualByComparingTo("40");
		assertThat(resultado.reacaoA()).isEqualByComparingTo("20");
		assertThat(resultado.reacaoB()).isEqualByComparingTo("20");
		assertThat(resultado.momentoMaximo()).isEqualByComparingTo("20");
		assertThat(resultado.cortanteMaximo()).isEqualByComparingTo("20");
	}

	@Test
	void deveIntegrarPerfilTriangularEConservarEquilibrio() {
		var resultado = calcular("4", List.of(trecho("0", "4", "0", "10", "0", "0"))).total();

		assertThat(resultado.cargaTotal()).isEqualByComparingTo("20");
		assertThat(resultado.reacaoA()).isCloseTo(new BigDecimal("6.666666666666666667"),
			org.assertj.core.api.Assertions.within(new BigDecimal("0.000000000001")));
		assertThat(resultado.reacaoB()).isCloseTo(new BigDecimal("13.333333333333333333"),
			org.assertj.core.api.Assertions.within(new BigDecimal("0.000000000001")));
		assertThat(resultado.reacaoA().add(resultado.reacaoB())).isCloseTo(resultado.cargaTotal(),
			org.assertj.core.api.Assertions.within(new BigDecimal("0.000000000001")));
		assertThat(resultado.momentoMaximo()).isCloseTo(new BigDecimal("10.264004785593345"),
			org.assertj.core.api.Assertions.within(new BigDecimal("0.000001")));
	}

	@Test
	void deveIntegrarPerfilTrapezoidalEmTrechosContinuos() {
		var resultado = calcular("4", List.of(
			trecho("0", "2", "0", "10", "0", "0"),
			trecho("2", "4", "10", "10", "0", "0"))).total();

		assertThat(resultado.cargaTotal()).isEqualByComparingTo("30");
		assertThat(resultado.reacaoA()).isCloseTo(new BigDecimal("11.666666666666666667"),
			org.assertj.core.api.Assertions.within(new BigDecimal("0.000000000001")));
		assertThat(resultado.reacaoB()).isCloseTo(new BigDecimal("18.333333333333333333"),
			org.assertj.core.api.Assertions.within(new BigDecimal("0.000000000001")));
	}

	@Test
	void deveRejeitarPerfilComLacunaOuCargaNegativa() {
		assertThatThrownBy(() -> calcular("4", List.of(
			trecho("0", "1", "1", "1", "0", "0"),
			trecho("1.1", "4", "1", "1", "0", "0"))))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class)
			.hasMessageContaining("contínuos");
		assertThatThrownBy(() -> calcular("4", List.of(trecho("0", "4", "-1", "0", "0", "0"))))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class)
			.hasMessageContaining("não podem ser negativas");
	}

	@Test
	void deveValidarEntradaTramoEPerfilCompleto() {
		assertThatThrownBy(() -> calculadora.calcular(null))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class).hasMessageContaining("ao menos um tramo");
		assertThatThrownBy(() -> calculadora.calcular(List.of()))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class).hasMessageContaining("ao menos um tramo");
		assertThatThrownBy(() -> calculadora.calcular(java.util.Arrays.asList((
			CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo) null)))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class).hasMessageContaining("Identificador");
		assertThatThrownBy(() -> calcularEntrada(null, "4", List.of()))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class).hasMessageContaining("Identificador");
		assertThatThrownBy(() -> calcularEntrada(" ", "4", List.of()))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class).hasMessageContaining("Identificador");
		assertThatThrownBy(() -> calcularEntrada("viga", null, List.of()))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class).hasMessageContaining("Comprimento");
		assertThatThrownBy(() -> calcularEntrada("viga", "0", List.of()))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class).hasMessageContaining("Comprimento");
		assertThatThrownBy(() -> calcularEntrada("viga", "4", null))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class).hasMessageContaining("perfil de carga");
		assertThatThrownBy(() -> calcularEntrada("viga", "4", List.of()))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class).hasMessageContaining("perfil de carga");
		assertThatThrownBy(() -> calcularEntrada("viga", "4", java.util.Arrays.asList((
			CalculadoraSolicitacoesVigaCompartilhada.TrechoCarga) null)))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class).hasMessageContaining("posições e ações completas");
		assertThatThrownBy(() -> calcularEntrada("viga", "4", List.of(new
			CalculadoraSolicitacoesVigaCompartilhada.TrechoCarga(BigDecimal.ZERO, BigDecimal.ONE, null,
				BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO))))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class).hasMessageContaining("posições e ações completas");
		assertThatThrownBy(() -> calcularEntrada("viga", "4", List.of(new
			CalculadoraSolicitacoesVigaCompartilhada.TrechoCarga(BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ZERO,
				BigDecimal.ZERO, BigDecimal.ZERO, null))))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class).hasMessageContaining("posições e ações completas");
		assertThatThrownBy(() -> calcular("4", List.of(trecho("0", "3", "1", "1", "0", "0"))))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class).hasMessageContaining("cobrir todo o comprimento");
	}

	@Test
	void deveValidarLimitesEValoresDoPerfilDeCarga() {
		assertThatThrownBy(() -> calcular("4", List.of(trecho("0", "0", "1", "1", "0", "0"))))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class).hasMessageContaining("contínuos");
		assertThatThrownBy(() -> calcular("4", List.of(trecho("0", "4", "0", "0", "-1", "0"))))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class).hasMessageContaining("não podem ser negativas");
		assertThatThrownBy(() -> calcular("4", List.of(trecho("0", "4", "0", "0", "0", "-1"))))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class).hasMessageContaining("não podem ser negativas");
		assertThatThrownBy(() -> calcular("4", List.of(trecho("0", "4", "0", "-1", "0", "0"))))
			.isInstanceOf(AnaliseGeometricaInvalidaException.class).hasMessageContaining("não podem ser negativas");
	}

	private CalculadoraSolicitacoesVigaCompartilhada.ResultadoTramo calcular(
		String comprimento, List<CalculadoraSolicitacoesVigaCompartilhada.TrechoCarga> trechos) {
		return calculadora.calcular(List.of(new CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo(
			"viga-teste", new BigDecimal(comprimento), trechos))).getFirst();
	}

	private void calcularEntrada(String identificador, String comprimento,
		List<CalculadoraSolicitacoesVigaCompartilhada.TrechoCarga> trechos) {
		calculadora.calcular(List.of(new CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo(identificador,
			comprimento == null ? null : new BigDecimal(comprimento), trechos)));
	}

	private CalculadoraSolicitacoesVigaCompartilhada.TrechoCarga trecho(String inicio, String fim,
		String permanenteInicio, String permanenteFim, String variavelInicio, String variavelFim) {
		return new CalculadoraSolicitacoesVigaCompartilhada.TrechoCarga(new BigDecimal(inicio), new BigDecimal(fim),
			new BigDecimal(permanenteInicio), new BigDecimal(permanenteFim),
			new BigDecimal(variavelInicio), new BigDecimal(variavelFim));
	}
}
