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

		BigDecimal larguraTotal = aberturas.stream()
			.map(abertura -> abertura.largura().multiply(BigDecimal.valueOf(abertura.quantidade())))
			.reduce(BigDecimal.ZERO, BigDecimal::add);

		if (larguraTotal.compareTo(comprimento) > 0) {
			throw new AnaliseGeometricaInvalidaException(
				"As aberturas entram em conflito: a soma das larguras não pode ser maior que o comprimento da parede"
			);
		}
	}

	private BigDecimal calcularAreaPorTipo(List<Abertura> aberturas, TipoAbertura tipo) {
		return aberturas.stream()
			.filter(abertura -> abertura.tipo() == tipo)
			.map(Abertura::calcularAreaTotal)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
	}
}
