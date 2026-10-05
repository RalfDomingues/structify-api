package io.github.ralfdomingues.structify.dominio.viga;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;

class CalculadoraResistenciaLajeConcretoTest {
	private final CalculadoraResistenciaLajeConcreto calculadora = new CalculadoraResistenciaLajeConcreto();

	@Test
	void deveReproduzirOraculoDaFaixaDeUmMetroEAtenderCargaModerada() {
		var resultado = calculadora.calcular(bd("0.12"), bd("25"), bd("3"),
			bd("3"), bd("0.5"), bd("1.5"));

		// As,min=180 mm²; Ø6,3/20 cm fornece 155,86 mm² e não atende; Ø8/20 cm fornece 251,327 mm².
		// MRd=10,09685214 kN.m; P_lim=8*MRd/3=26,92493903 kN; Pd=(1,35*3+1,5*0,5+1,5*1,5)*3=21,15 kN.
		assertThat(resultado.perfil()).isEqualTo("FAIXA_1M_C25_CA50_Ø8_CADA_20CM");
		assertThat(resultado.cargaSolicitanteKN()).isEqualByComparingTo("21.150");
		assertThat(resultado.limiteResistenteKN()).isCloseTo(bd("26.92493903"), Offset.offset(bd("0.00000002")));
		assertThat(resultado.capacidadeSuficiente()).isTrue();
	}

	@Test
	void deveReprovarCargaAltaSemAlterarOLimiteDoPerfil() {
		var moderada = calculadora.calcular(bd("0.12"), bd("25"), bd("3"), bd("3"), bd("0.5"), bd("1.5"));
		var alta = calculadora.calcular(bd("0.12"), bd("25"), bd("3"), bd("3"), bd("0.5"), bd("10"));

		assertThat(alta.limiteResistenteKN()).isEqualByComparingTo(moderada.limiteResistenteKN());
		assertThat(alta.capacidadeSuficiente()).isFalse();
	}

	@Test
	void deveInformarDadosInsuficientesQuandoClasseOuPerfilSairDoRecorte() {
		assertThat(calculadora.calcular(bd("0.12"), bd("32"), bd("3"), bd("3"), bd("0"), bd("0")).estado())
			.isEqualTo("DADOS_INSUFICIENTES");
		assertThat(calculadora.calcular(bd("0.50"), bd("25"), bd("3"), bd("12.5"), bd("0"), bd("0")).estado())
			.isEqualTo("DADOS_INSUFICIENTES");
	}

	@Test
	void deveRejeitarGeometriaOuCargaInvalida() {
		assertThatThrownBy(() -> calculadora.calcular(BigDecimal.ZERO, bd("25"), bd("3"), bd("3"), bd("0"), bd("0")))
			.isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Espessura");
		assertThatThrownBy(() -> calculadora.calcular(bd("0.12"), bd("25"), bd("3"), bd("-1"), bd("0"), bd("0")))
			.isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Peso próprio");
	}

	private BigDecimal bd(String valor) { return new BigDecimal(valor); }
}
