package io.github.ralfdomingues.structify.dominio.madeira;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CalculadoraEstruturaMadeiraTest {
	@Test
	void deveConservarPesoDaVedacaoEVigasAteOsPilaresSemDuplicarParedeNoFrechal() {
		var parametros = new InventarioEstruturaMadeira.Parametros(new BigDecimal("0.06"),
			new BigDecimal("0.16"), new BigDecimal("0.12"), new BigDecimal("0.12"),
			new BigDecimal("5.3955"));
		var inventario = InventarioEstruturaMadeira.calcular(
			List.of(BigDecimal.ZERO, new BigDecimal("3.00"), new BigDecimal("8.00")),
			new BigDecimal("3.00"), parametros);
		var pesosVedacao = List.of(new BigDecimal("2.00"), new BigDecimal("3.00"));

		var resultado = new CalculadoraEstruturaMadeira().calcular(inventario, pesosVedacao);

		assertThat(resultado.baldrames()).hasSize(2);
		assertThat(resultado.frechais()).hasSize(2);
		assertThat(resultado.baldrames().getFirst().vao()).isEqualByComparingTo("2.98");
		assertThat(resultado.frechais()).allSatisfy(frechal ->
			assertThat(frechal.parcelasCarga()).extracting(CalculadoraVigaMadeira.ParcelaCarga::codigo)
				.containsExactly("PESO_PROPRIO"));
		BigDecimal cargasNosPilares = resultado.cargasAxiaisPilares().stream()
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		assertThat(cargasNosPilares).isEqualByComparingTo(
			inventario.pesoProprioTotal().add(new BigDecimal("5.00")));
		assertThat(resultado.estadoVerificacaoEstrutural()).isEqualTo("NAO_VERIFICADO");
	}

	@Test
	void deveManterParcelasPermanentesEVariaveisDoPisoAteOFrechal() {
		var parametros = new InventarioEstruturaMadeira.Parametros(new BigDecimal("0.06"),
			new BigDecimal("0.16"), new BigDecimal("0.12"), new BigDecimal("0.12"),
			new BigDecimal("5.3955"));
		var inventario = InventarioEstruturaMadeira.calcular(new BigDecimal("4"),
			new BigDecimal("3"), 1, parametros);
		var resultado = new CalculadoraEstruturaMadeira().calcular(inventario,
			List.of(new BigDecimal("2")), List.of(new BigDecimal("1.20")), List.of(new BigDecimal("0.80")));
		var frechal = resultado.frechais().getFirst();

		assertThat(frechal.parcelasCarga()).extracting(CalculadoraVigaMadeira.ParcelaCarga::natureza)
			.containsExactly("PERMANENTE", "VARIAVEL", "PERMANENTE");
		assertThat(frechal.momentoPermanenteCaracteristico().add(frechal.momentoVariavelCaracteristico()))
			.isEqualByComparingTo(frechal.momentoFletorMaximo());
		assertThat(frechal.resistenciaFlexao().estado()).isEqualTo("CALCULADO_COMPARAVEL");
		assertThat(resultado.limitesCargaPilares()).allSatisfy(limite -> {
			assertThat(limite.estado()).isEqualTo("CALCULADO_COMPARAVEL");
			assertThat(limite.cargaSolicitanteKN()).isPositive();
			assertThat(limite.limiteResistenteKN()).isPositive();
		});
		var primeiroEsteio = inventario.pecas().stream()
			.filter(peca -> peca.tipo() == InventarioEstruturaMadeira.TipoPeca.PILAR).findFirst().orElseThrow();
		var solicitacaoEsperada = primeiroEsteio.pesoProprio().multiply(new BigDecimal("1.3"))
			.add(resultado.baldrames().getFirst().reacaoApoioA().multiply(new BigDecimal("1.3")))
			.add(frechal.reacaoPermanenteCaracteristica().multiply(new BigDecimal("1.3")))
			.add(frechal.reacaoVariavelCaracteristica().multiply(new BigDecimal("1.4")));
		assertThat(resultado.limitesCargaPilares().getFirst().cargaSolicitanteKN())
			.as("a reação qL/2 já representa o apoio e não pode ser dividida novamente")
			.isEqualByComparingTo(solicitacaoEsperada);
	}
}
