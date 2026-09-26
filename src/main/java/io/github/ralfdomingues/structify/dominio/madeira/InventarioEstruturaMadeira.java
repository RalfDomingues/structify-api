package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Inventario geometrico da gaiola de madeira da Casa de Araucaria.
 * Nao executa verificacao resistente e nao reutiliza elementos de concreto.
 */
public final class InventarioEstruturaMadeira {
	private InventarioEstruturaMadeira() { }

	public static Resultado calcular(BigDecimal comprimento, BigDecimal altura, int quantidadePaineis,
		Parametros parametros) {
		validarPositivo(comprimento, "Comprimento");
		if (quantidadePaineis < 1) throw new IllegalArgumentException("Quantidade de paineis deve ser positiva");
		BigDecimal vao = comprimento.divide(BigDecimal.valueOf(quantidadePaineis), 12, RoundingMode.HALF_UP);
		List<BigDecimal> eixos = new ArrayList<>();
		for (int indice = 0; indice <= quantidadePaineis; indice++) {
			eixos.add(indice == quantidadePaineis ? comprimento : vao.multiply(BigDecimal.valueOf(indice)));
		}
		return calcular(eixos, altura, parametros);
	}

	/** Usa os mesmos eixos da distribuicao exibida na cena, sem redistribuir os paineis. */
	public static Resultado calcular(List<BigDecimal> eixos, BigDecimal altura, Parametros parametros) {
		validarPositivo(altura, "Altura");
		if (parametros == null) throw new IllegalArgumentException("Parametros da estrutura sao obrigatorios");
		if (eixos == null || eixos.size() < 2 || eixos.getFirst() == null
			|| eixos.getFirst().compareTo(BigDecimal.ZERO) != 0) {
			throw new IllegalArgumentException("Eixos devem iniciar em zero e conter ao menos um painel");
		}
		for (int indice = 1; indice < eixos.size(); indice++) {
			if (eixos.get(indice) == null || eixos.get(indice).compareTo(eixos.get(indice - 1)) <= 0) {
				throw new IllegalArgumentException("Eixos dos paineis devem ser estritamente crescentes");
			}
		}
		int quantidadePaineis = eixos.size() - 1;
		List<Peca> pecas = new ArrayList<>();
		for (int indice = 0; indice < quantidadePaineis; indice++) {
			BigDecimal inicio = eixos.get(indice);
			BigDecimal fim = eixos.get(indice + 1);
			pecas.add(criarViga(TipoPeca.BALDRAME, indice + 1, inicio, fim, parametros));
			pecas.add(criarViga(TipoPeca.FRECHAL, indice + 1, inicio, fim, parametros));
		}
		for (int indice = 0; indice <= quantidadePaineis; indice++) {
			BigDecimal eixo = eixos.get(indice);
			BigDecimal volume = altura.multiply(parametros.larguraPilar()).multiply(parametros.profundidadePilar());
			pecas.add(new Peca(TipoPeca.PILAR, indice + 1, eixo, eixo, BigDecimal.ZERO, altura,
				parametros.larguraPilar(), parametros.profundidadePilar(), volume,
				volume.multiply(parametros.pesoEspecifico())));
		}

		BigDecimal volumeTotal = pecas.stream().map(Peca::volume)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal pesoTotal = pecas.stream().map(Peca::pesoProprio)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		return new Resultado(List.copyOf(pecas), volumeTotal, pesoTotal,
			"Geometria por eixos: um baldrame e um frechal por painel; pilares nos extremos e nas divisoes.",
			"Szucs e Batista (2007); Batista (2007), secoes 3.5.2 a 3.5.5.",
			"Inventario preliminar sem verificacao resistente, ligacoes, contraventamento, encontros ou perdas de compra.");
	}

	private static Peca criarViga(TipoPeca tipo, int indice, BigDecimal inicio, BigDecimal fim,
		Parametros parametros) {
		BigDecimal comprimento = fim.subtract(inicio);
		BigDecimal volume = comprimento.multiply(parametros.larguraViga()).multiply(parametros.alturaViga());
		return new Peca(tipo, indice, inicio, fim, comprimento, BigDecimal.ZERO,
			parametros.larguraViga(), parametros.alturaViga(), volume,
			volume.multiply(parametros.pesoEspecifico()));
	}

	private static void validarPositivo(BigDecimal valor, String nome) {
		if (valor == null || valor.signum() <= 0) throw new IllegalArgumentException(nome + " deve ser positivo");
	}

	public enum TipoPeca { BALDRAME, FRECHAL, PILAR }

	public record Parametros(BigDecimal larguraViga, BigDecimal alturaViga,
		BigDecimal larguraPilar, BigDecimal profundidadePilar, BigDecimal pesoEspecifico) {
		public Parametros {
			validarPositivo(larguraViga, "Largura da viga");
			validarPositivo(alturaViga, "Altura da viga");
			validarPositivo(larguraPilar, "Largura do pilar");
			validarPositivo(profundidadePilar, "Profundidade do pilar");
			validarPositivo(pesoEspecifico, "Peso especifico");
		}
	}

	public record Peca(TipoPeca tipo, int indice, BigDecimal inicioHorizontal,
		BigDecimal fimHorizontal, BigDecimal comprimento, BigDecimal altura,
		BigDecimal larguraSecao, BigDecimal alturaOuProfundidadeSecao,
		BigDecimal volume, BigDecimal pesoProprio) { }

	public record Resultado(List<Peca> pecas, BigDecimal volumeTotal, BigDecimal pesoProprioTotal,
		String memoriaCalculo, String fonte, String limitacoes) {
		public List<Peca> pecasDoTipo(TipoPeca tipo) {
			return pecas.stream().filter(peca -> peca.tipo() == tipo).toList();
		}
	}
}
