package io.github.ralfdomingues.structify.dominio.regratecnica;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RegraResistenciaParedeTest {
	private final RegraResistenciaParede regra = new RegraResistenciaParede();

	@ParameterizedTest(name = "{0} deve impedir limite resistente artificial")
	@CsvSource({
		"BLOCO_CERAMICO, 0.09, 1.96",
		"BLOCO_CONCRETO, 0.09, 3.08",
		"TABUA_E_MATA_JUNTA, 0.10, 0.60"
	})
	void deveManterDadosInsuficientesNosTresCenarios(String codigoMaterial, String espessura,
		String cargaLinear) {
		var resultado = regra.avaliar(new Parede(bd("8"), bd("2.8"), bd(espessura)),
			Material.valueOf(codigoMaterial), bd(cargaLinear));

		assertThat(resultado.valor()).isNull();
		assertThat(resultado.unidade()).isEqualTo("kN/m");
		assertThat(resultado.aplicavel()).isFalse();
		assertThat(resultado.estadoVerificacaoEstrutural()).isEqualTo("NAO_VERIFICADO");
		assertThat(resultado.confiabilidadeRegra()).isEqualTo("DADOS INSUFICIENTES");
		assertThat(resultado.memoriaCalculo()).contains(cargaLinear + " kN/m");
		assertThat(resultado.fonte()).isNotBlank();
		assertThat(resultado.limitacoes()).contains("Sem limite numerico");
	}

	private BigDecimal bd(String valor) { return new BigDecimal(valor); }
}
