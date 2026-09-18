package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;
import java.util.List;

public record Parede(BigDecimal comprimento, BigDecimal altura, BigDecimal espessura) {

	public BigDecimal calcularArea() {
		return comprimento.multiply(altura);
	}

	public BigDecimal calcularVolume() {
		return calcularArea().multiply(espessura);
	}

	public BigDecimal calcularAreaPortas(List<Abertura> aberturas) {
		return calcularAreaPorTipo(aberturas, TipoAbertura.PORTA);
	}

	public BigDecimal calcularAreaJanelas(List<Abertura> aberturas) {
		return calcularAreaPorTipo(aberturas, TipoAbertura.JANELA);
	}

	public BigDecimal calcularAreaAberturas(List<Abertura> aberturas) {
		return aberturas.stream()
			.map(Abertura::calcularAreaTotal)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	public BigDecimal calcularAreaLiquida(List<Abertura> aberturas) {
		return calcularArea().subtract(calcularAreaAberturas(aberturas));
	}

	public BigDecimal calcularVolumeLiquido(List<Abertura> aberturas) {
		return calcularAreaLiquida(aberturas).multiply(espessura);
	}

	public void validarEncaixeAberturas(List<Abertura> aberturas) {
		validarEncaixeAberturas(aberturas, false);
	}

	public void validarEncaixeAberturas(List<Abertura> aberturas, boolean possuiElementosLocaisDeAlvenaria) {
		for (Abertura abertura : aberturas) {
			if (abertura.largura().compareTo(comprimento) > 0) {
				throw new AnaliseGeometricaInvalidaException(
					"A largura de uma abertura não pode ser maior que o comprimento da parede"
				);
			}

			if (abertura.altura().compareTo(altura) > 0) {
				throw new AnaliseGeometricaInvalidaException(
					"A altura de uma abertura não pode ser maior que a altura da parede"
				);
			}
		}

		List<Abertura> posicionadas = aberturas.stream().filter(Abertura::possuiPosicaoInformada).toList();
		for (Abertura abertura : posicionadas) {
			BigDecimal afastamento = afastamentoAplicavel(abertura, possuiElementosLocaisDeAlvenaria);
			if (abertura.quantidade() != 1) {
				throw new AnaliseGeometricaInvalidaException("Aberturas posicionadas devem ser enviadas como instâncias individuais");
			}
			if (abertura.tipo() == TipoAbertura.JANELA && abertura.distanciaPiso() == null) {
				throw new AnaliseGeometricaInvalidaException("A distância da janela ao piso é obrigatória para analisar sua posição");
			}
			BigDecimal baseMinima = abertura.tipo() == TipoAbertura.PORTA ? BigDecimal.ZERO : afastamento;
			if (abertura.inicioHorizontal().compareTo(afastamento) < 0
				|| abertura.fimHorizontal().compareTo(comprimento.subtract(afastamento)) > 0
				|| abertura.base().compareTo(baseMinima) < 0
				|| abertura.topo().compareTo(altura.subtract(afastamento)) > 0) {
				throw new AnaliseGeometricaInvalidaException(
					afastamento.signum() == 0
						? "A abertura deve permanecer dentro da parede; a zona de verga ou contraverga será avaliada separadamente"
						: "A abertura deve manter 5 cm das laterais e do topo da parede; janelas também devem manter 5 cm do piso"
				);
			}
		}
		for (int indice = 0; indice < posicionadas.size(); indice++) {
			for (int outroIndice = indice + 1; outroIndice < posicionadas.size(); outroIndice++) {
				BigDecimal afastamento = afastamentoAplicavel(posicionadas.get(indice), possuiElementosLocaisDeAlvenaria)
					.max(afastamentoAplicavel(posicionadas.get(outroIndice), possuiElementosLocaisDeAlvenaria));
				if (naoRespeitamAfastamento(posicionadas.get(indice), posicionadas.get(outroIndice), afastamento)) {
					throw new AnaliseGeometricaInvalidaException(afastamento.signum() == 0
						? "As zonas técnicas das aberturas não podem se sobrepor"
						: "As aberturas posicionadas devem manter pelo menos 5 cm entre si");
				}
			}
		}

		BigDecimal larguraTotal = aberturas.stream().filter(abertura -> !abertura.possuiPosicaoInformada())
			.map(abertura -> abertura.largura().multiply(BigDecimal.valueOf(abertura.quantidade())))
			.reduce(BigDecimal.ZERO, BigDecimal::add);

		if (larguraTotal.compareTo(comprimento) > 0) {
			throw new AnaliseGeometricaInvalidaException(
				"As aberturas entram em conflito: a soma das larguras não pode ser maior que o comprimento da parede"
			);
		}
	}

	private BigDecimal afastamentoAplicavel(Abertura abertura, boolean possuiElementosLocaisDeAlvenaria) {
		return possuiElementosLocaisDeAlvenaria && abertura.largura().compareTo(new BigDecimal("1.50")) <= 0
			? BigDecimal.ZERO : PoliticaPosicionamentoAberturas.AFASTAMENTO_OPERACIONAL;
	}

	private boolean naoRespeitamAfastamento(Abertura primeira, Abertura segunda, BigDecimal afastamento) {
		BigDecimal metade = afastamento.divide(BigDecimal.valueOf(2));
		return primeira.inicioHorizontal().subtract(metade).compareTo(segunda.fimHorizontal().add(metade)) < 0
			&& primeira.fimHorizontal().add(metade).compareTo(segunda.inicioHorizontal().subtract(metade)) > 0
			&& primeira.base().subtract(metade).compareTo(segunda.topo().add(metade)) < 0
			&& primeira.topo().add(metade).compareTo(segunda.base().subtract(metade)) > 0;
	}

	private BigDecimal calcularAreaPorTipo(List<Abertura> aberturas, TipoAbertura tipo) {
		return aberturas.stream()
			.filter(abertura -> abertura.tipo() == tipo)
			.map(Abertura::calcularAreaTotal)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
	}
}
