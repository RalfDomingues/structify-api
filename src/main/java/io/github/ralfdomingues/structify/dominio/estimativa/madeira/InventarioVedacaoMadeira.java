package io.github.ralfdomingues.structify.dominio.estimativa.madeira;

import io.github.ralfdomingues.structify.dominio.estimativa.*;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Inventario fisico do fechamento, independente da estrutura e de equivalencias comerciais. */
public final class InventarioVedacaoMadeira {
	private InventarioVedacaoMadeira() { }

	public static Resultado calcular(Parede parede, List<Abertura> aberturas, Parametros parametros) {
		List<GeometriaMadeira.TrechoMataJunta> trechos =
			GeometriaMadeira.trechosMataJuntas(parede, aberturas, parametros.moduloTabua());
		BigDecimal areaTabuas = parede.calcularAreaLiquida(aberturas);
		BigDecimal metrosMataJuntas = trechos.stream()
			.map(trecho -> trecho.topo().subtract(trecho.base()))
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal volumeTabuas = areaTabuas.multiply(parametros.espessuraTabua());
		BigDecimal volumeMataJuntas = metrosMataJuntas.multiply(parametros.larguraMataJunta())
			.multiply(parametros.espessuraMataJunta());
		return new Resultado(areaTabuas, metrosMataJuntas, volumeTabuas, volumeMataJuntas,
			volumeTabuas.add(volumeMataJuntas), trechos);
	}

	/** Recorta o inventario global sem reiniciar a modulacao nas juntas dos paineis. */
	public static Resultado calcularTrecho(Parede parede, List<Abertura> aberturas,
		Parametros parametros, BigDecimal inicio, BigDecimal fim) {
		if (inicio == null || fim == null || inicio.signum() < 0 || fim.compareTo(inicio) <= 0
			|| fim.compareTo(parede.comprimento()) > 0) {
			throw new IllegalArgumentException("Trecho deve estar contido na parede e ter comprimento positivo");
		}
		BigDecimal areaAberturas = GeometriaMadeira.posicionarAberturas(aberturas).stream()
			.map(vao -> {
				BigDecimal larguraNoTrecho = vao.fim().min(fim).subtract(vao.inicio().max(inicio))
					.max(BigDecimal.ZERO);
				return larguraNoTrecho.multiply(vao.topo().subtract(vao.base()));
			}).reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal areaTabuas = fim.subtract(inicio).multiply(parede.altura()).subtract(areaAberturas);
		List<GeometriaMadeira.TrechoMataJunta> trechos = GeometriaMadeira
			.trechosMataJuntas(parede, aberturas, parametros.moduloTabua()).stream()
			.filter(trecho -> trecho.x().compareTo(inicio) >= 0 && trecho.x().compareTo(fim) < 0)
			.toList();
		BigDecimal metros = trechos.stream().map(trecho -> trecho.topo().subtract(trecho.base()))
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal volumeTabuas = areaTabuas.multiply(parametros.espessuraTabua());
		BigDecimal volumeMataJuntas = metros.multiply(parametros.larguraMataJunta())
			.multiply(parametros.espessuraMataJunta());
		return new Resultado(areaTabuas, metros, volumeTabuas, volumeMataJuntas,
			volumeTabuas.add(volumeMataJuntas), trechos);
	}

	public record Parametros(BigDecimal moduloTabua, BigDecimal espessuraTabua,
		BigDecimal larguraMataJunta, BigDecimal espessuraMataJunta) {
		public Parametros {
			validarPositivo(moduloTabua, "Modulo da tabua");
			validarPositivo(espessuraTabua, "Espessura da tabua");
			validarPositivo(larguraMataJunta, "Largura da mata-junta");
			validarPositivo(espessuraMataJunta, "Espessura da mata-junta");
		}

		private static void validarPositivo(BigDecimal valor, String nome) {
			if (valor == null || valor.signum() <= 0) throw new IllegalArgumentException(nome + " deve ser positivo");
		}
	}

	public record Resultado(BigDecimal areaTabuas, BigDecimal metrosMataJuntas,
		BigDecimal volumeTabuas, BigDecimal volumeMataJuntas, BigDecimal volumeTotal,
		List<GeometriaMadeira.TrechoMataJunta> trechosMataJuntas) {
		public int quantidadeTabuas(BigDecimal altura, BigDecimal moduloTabua) {
			return areaTabuas.divide(altura.multiply(moduloTabua), 0, RoundingMode.CEILING).intValueExact();
		}
		public int quantidadeMataJuntas() { return trechosMataJuntas.size(); }
	}
}
