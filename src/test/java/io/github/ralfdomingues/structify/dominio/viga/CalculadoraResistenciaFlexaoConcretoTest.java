package io.github.ralfdomingues.structify.dominio.viga;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CalculadoraResistenciaFlexaoConcretoTest {
	private final CalculadoraResistenciaFlexaoConcreto calculadora = new CalculadoraResistenciaFlexaoConcreto();

	@Test
	void confereOraculoIndependenteParaSecaoRetangularC25ComDuasBarrasDeOito() {
		// As=2*pi*8^2/4; d=400-30-6.3-4=359.7 mm; x=As*fyd/(0.85*0.8*fcd*b).
		// MRd=As*fyd*(d-0.4x)=15.1977 kN.m, calculado fora da implementacao.
		var r = calculadora.calcular(new BigDecimal("0.12"), new BigDecimal("0.40"), new BigDecimal("25"),
			new BigDecimal("1"), BigDecimal.ZERO, BigDecimal.ZERO);
		assertThat(r.estado()).isEqualTo("CALCULADO_COMPARAVEL");
		assertThat(r.quantidadeBarras()).isEqualTo(2);
		assertThat(r.diametroBarrasMm()).isEqualByComparingTo("8");
		assertThat(r.areaAcoMm2()).isCloseTo(new BigDecimal("100.53096491"), org.assertj.core.data.Offset.offset(new BigDecimal("0.00000001")));
		assertThat(r.momentoResistenteKNm()).isCloseTo(new BigDecimal("15.19772139"), org.assertj.core.data.Offset.offset(new BigDecimal("0.00000002")));
		assertThat(r.momentoSolicitanteKNm()).isEqualByComparingTo("1.35");
	}

	@Test
	void naoFabricaResistenciaParaClasseNaoTabuladaNoPerfil() {
		var r = calculadora.calcular(new BigDecimal("0.12"), new BigDecimal("0.40"), new BigDecimal("55"),
			BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
		assertThat(r.estado()).isEqualTo("DADOS_INSUFICIENTES");
		assertThat(r.momentoResistenteKNm()).isNull();
	}

	@ParameterizedTest
	@CsvSource({"20, 72.00", "35, 78.72", "45, 93.12", "50, 99.84"})
	void classesTabuladasRecalculamArmaduraMinimaDaMesmaSecao(String fck, String areaMinima) {
		var resultado = calculadora.calcular(new BigDecimal("0.12"), new BigDecimal("0.40"),
			new BigDecimal(fck), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
		assertThat(resultado.estado()).isEqualTo("CALCULADO_COMPARAVEL");
		assertThat(resultado.areaMinimaMm2()).isEqualByComparingTo(areaMinima);
		assertThat(resultado.momentoResistenteKNm()).isPositive();
	}

	@Test
	void deveConverterSolicitacaoELimiteParaCargaEquivalenteNoMesmoVao() {
		var atende = calculadora.calcular(new BigDecimal("0.12"), new BigDecimal("0.40"), new BigDecimal("25"),
			new BigDecimal("1"), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("4"));
		var falha = calculadora.calcular(new BigDecimal("0.12"), new BigDecimal("0.40"), new BigDecimal("25"),
			new BigDecimal("20"), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("4"));

		assertThat(atende.cargaSolicitanteEquivalenteKN()).isEqualByComparingTo("2.70000000");
		assertThat(atende.limiteCargaEquivalenteKN()).isCloseTo(new BigDecimal("30.39544278"),
			org.assertj.core.data.Offset.offset(new BigDecimal("0.00000003")));
		assertThat(atende.secaoAtende()).isTrue();
		assertThat(falha.secaoAtende()).isFalse();
		assertThat(falha.limiteCargaEquivalenteKN()).isEqualByComparingTo(atende.limiteCargaEquivalenteKN());
	}

	@Test
	void deveRejeitarGeometriaMomentoOuVaoInvalido() {
		assertThatThrownBy(() -> calculadora.calcular(BigDecimal.ZERO, new BigDecimal("0.40"), new BigDecimal("25"),
			BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> calculadora.calcular(new BigDecimal("0.12"), new BigDecimal("0.40"), new BigDecimal("25"),
			new BigDecimal("-1"), BigDecimal.ZERO, BigDecimal.ZERO)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> calculadora.calcular(new BigDecimal("0.12"), new BigDecimal("0.40"), new BigDecimal("25"),
			BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO)).isInstanceOf(IllegalArgumentException.class);
	}
}
