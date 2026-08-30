package io.github.ralfdomingues.structify.dominio.avaliacao;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.regratecnica.NivelResultadoRegra;
import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class AvaliadorConfiguracaoTest {

	@Test
	void deveClassificarComoInadequadaEExplicarOImpedimento() {
		var estimativa = new EstimativaMaterial("BLOCO", "Bloco", BigDecimal.TEN, "un", BigDecimal.ZERO, "memória");
		var regra = new ResultadoRegraTecnica("REGRA-001", "Carga da parede", NivelResultadoRegra.ALERTA,
			false, "Espessura fora da aplicabilidade.", null, "kN/m", null, "fonte", "limite", "1", "interpretação",
			"não aplicável", "referência");
		var distribuicao = new ResultadoDistribuicaoEstrutural("PAINEL-GEO-001", 1, 0,
			new BigDecimal("4.5"), new BigDecimal("3"), new BigDecimal("7"), List.of(), List.of(),
			"NAO_VERIFICADO", "memória", "fonte", "limitações");

		var avaliacao = new AvaliadorConfiguracao().avaliar(estimativa, List.of(regra), distribuicao, false, false);

		assertThat(avaliacao.estado()).isEqualTo(EstadoAvaliacao.CONFIGURACAO_INADEQUADA);
		assertThat(avaliacao.impedimentos()).singleElement().asString().contains("Espessura fora da aplicabilidade");
	}
}
