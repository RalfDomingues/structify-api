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
			if (abertura.quantidade() != 1) {
				throw new AnaliseGeometricaInvalidaException("Aberturas posicionadas devem ser enviadas como instâncias individuais");
			}
			if (abertura.tipo() == TipoAbertura.JANELA && abertura.distanciaPiso() == null) {
				throw new AnaliseGeometricaInvalidaException("A distância da janela ao piso é obrigatória para analisar sua posição");
			}
			if (abertura.inicioHorizontal().compareTo(BigDecimal.ZERO) < 0 || abertura.fimHorizontal().compareTo(comprimento) > 0
				|| abertura.base().compareTo(BigDecimal.ZERO) < 0 || abertura.topo().compareTo(altura) > 0) {
				throw new AnaliseGeometricaInvalidaException("A posição informada mantém a abertura fora dos limites da parede");
			}
		}
		for (int indice = 0; indice < posicionadas.size(); indice++) {
			for (int outroIndice = indice + 1; outroIndice < posicionadas.size(); outroIndice++) {
				if (interceptam(posicionadas.get(indice), posicionadas.get(outroIndice))) {
					throw new AnaliseGeometricaInvalidaException("As aberturas posicionadas não podem se sobrepor");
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

	private boolean interceptam(Abertura primeira, Abertura segunda) {
		return primeira.inicioHorizontal().compareTo(segunda.fimHorizontal()) < 0
			&& primeira.fimHorizontal().compareTo(segunda.inicioHorizontal()) > 0
			&& primeira.base().compareTo(segunda.topo()) < 0
			&& primeira.topo().compareTo(segunda.base()) > 0;
	}

	private BigDecimal calcularAreaPorTipo(List<Abertura> aberturas, TipoAbertura tipo) {
		return aberturas.stream()
			.filter(abertura -> abertura.tipo() == tipo)
			.map(Abertura::calcularAreaTotal)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
	}
}
