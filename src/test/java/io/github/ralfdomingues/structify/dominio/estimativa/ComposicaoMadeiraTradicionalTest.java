package io.github.ralfdomingues.structify.dominio.estimativa;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class ComposicaoMadeiraTradicionalTest {

	private final ComposicaoMadeiraTradicional composicao = new ComposicaoMadeiraTradicional();

	@Test
	void deveDescontarMataJuntasNaPosicaoRealDaJanela() {
		Parede parede = new Parede(new BigDecimal("2.00"), new BigDecimal("3.00"), new BigDecimal("0.10"));
		Abertura sobreJunta = new Abertura(TipoAbertura.JANELA, new BigDecimal("0.20"),
			new BigDecimal("1.00"), 1, new BigDecimal("0.44"), new BigDecimal("1.00"));
		Abertura entreJuntas = new Abertura(TipoAbertura.JANELA, new BigDecimal("0.20"),
			new BigDecimal("1.00"), 1, new BigDecimal("0.55"), new BigDecimal("1.00"));

		assertThat(GeometriaMadeira.metrosMataJuntas(parede, List.of(sobreJunta)))
			.isEqualByComparingTo("52.00");
		assertThat(GeometriaMadeira.metrosMataJuntas(parede, List.of(entreJuntas)))
			.isEqualByComparingTo("54.00");
		assertThat(componente(composicao.estimar(parede, List.of(sobreJunta),
			Material.TABUA_E_MATA_JUNTA), "Mata-juntas de 6 cm").memoriaCalculo()).contains("52.00 m lineares");
	}

	@Test
	void deveEstimarParedeCurtaSemCriarMataJuntaInexistente() {
		Parede parede = new Parede(new BigDecimal("0.15"), new BigDecimal("3.00"), new BigDecimal("0.10"));

		EstimativaMaterial estimativa = composicao.estimar(parede, List.of(), Material.TABUA_E_MATA_JUNTA);

		assertThat(componente(estimativa, "Tábuas equivalentes de 22 cm").quantidade()).isEqualByComparingTo("1");
		assertThat(componente(estimativa, "Mata-juntas de 6 cm").quantidade()).isEqualByComparingTo("0");
	}

	@Test
	void deveDescontarVaoTotalDoFechamentoEDasMataJuntas() {
		Parede parede = new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.10"));
		List<Abertura> aberturas = List.of(
			new Abertura(TipoAbertura.JANELA, new BigDecimal("4.00"), new BigDecimal("3.00"), 1)
		);

		EstimativaMaterial estimativa = composicao.estimar(parede, aberturas, Material.TABUA_E_MATA_JUNTA);

		assertThat(estimativa.quantidade()).isEqualByComparingTo("0.0000");
		assertThat(componente(estimativa, "Tábuas equivalentes de 22 cm").quantidade()).isEqualByComparingTo("0");
		assertThat(componente(estimativa, "Mata-juntas de 6 cm").quantidade()).isEqualByComparingTo("0");
		assertThat(componente(estimativa, "Caibros para enquadramento dos vãos").quantidade())
			.isEqualByComparingTo("5");
	}

	@Test
	void deveTratarMultiplasAberturasNoFechamentoMataJuntasEEnquadramento() {
		Parede parede = new Parede(new BigDecimal("4.00"), new BigDecimal("3.00"), new BigDecimal("0.10"));
		List<Abertura> aberturas = List.of(
			new Abertura(TipoAbertura.PORTA, new BigDecimal("0.80"), new BigDecimal("2.10"), 1),
			new Abertura(TipoAbertura.JANELA, new BigDecimal("1.20"), new BigDecimal("1.00"), 2)
		);

		EstimativaMaterial estimativa = composicao.estimar(parede, aberturas, Material.TABUA_E_MATA_JUNTA);

		assertThat(estimativa.quantidade()).isEqualByComparingTo("7.9200");
		assertThat(componente(estimativa, "Tábuas equivalentes de 22 cm").quantidade()).isEqualByComparingTo("12");
		assertThat(componente(estimativa, "Mata-juntas de 6 cm").quantidade()).isEqualByComparingTo("25");
		assertThat(componente(estimativa, "Caibros para enquadramento dos vãos").quantidade())
			.isEqualByComparingTo("5");
		assertThat(componente(estimativa, "Quadros inferior e superior").quantidade())
			.isEqualByComparingTo("2");
	}

	private EstimativaComponente componente(EstimativaMaterial estimativa, String nome) {
		return estimativa.componentes().stream()
			.filter(componente -> componente.componente().equals(nome))
			.findFirst()
			.orElseThrow();
	}
}
