package io.github.ralfdomingues.structify.dominio.estimativa.madeira;

import io.github.ralfdomingues.structify.dominio.estimativa.*;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Geometria comum aos quantitativos e ao peso próprio da composição de madeira. */
public final class GeometriaMadeira {
	private GeometriaMadeira() { }

	/** Comprimento instalado conforme a modulacao informada para a variante. */
	public static BigDecimal metrosMataJuntas(Parede parede, List<Abertura> aberturas, BigDecimal moduloTabua) {
		return trechosMataJuntas(parede, aberturas, moduloTabua).stream()
			.map(trecho -> trecho.topo().subtract(trecho.base()))
			.reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	/** Retorna apenas madeira instalada; cada trecho tem posicao e face para a cena. */
	public static List<TrechoMataJunta> trechosMataJuntas(Parede parede, List<Abertura> aberturas,
		BigDecimal moduloTabua) {
		if (moduloTabua == null || moduloTabua.signum() <= 0) {
			throw new IllegalArgumentException("O modulo da tabua deve ser positivo");
		}
		List<Vao> vaos = posicionarAberturas(aberturas);
		List<TrechoMataJunta> trechos = new ArrayList<>();
		for (BigDecimal x = moduloTabua; x.compareTo(parede.comprimento()) < 0; x = x.add(moduloTabua)) {
			BigDecimal posicao = x;
			BigDecimal cursor = BigDecimal.ZERO;
			List<Vao> interceptados = vaos.stream()
				.filter(vao -> posicao.compareTo(vao.inicio()) > 0 && posicao.compareTo(vao.fim()) < 0)
				.sorted(Comparator.comparing(Vao::base)).toList();
			for (Vao vao : interceptados) {
				BigDecimal inicioAberto = vao.base().max(cursor);
				if (inicioAberto.compareTo(cursor) > 0) adicionarNasDuasFaces(trechos, x, cursor, inicioAberto);
				cursor = cursor.max(vao.topo());
			}
			if (cursor.compareTo(parede.altura()) < 0) adicionarNasDuasFaces(trechos, x, cursor, parede.altura());
		}
		return List.copyOf(trechos);
	}

	private static void adicionarNasDuasFaces(List<TrechoMataJunta> trechos, BigDecimal x,
		BigDecimal base, BigDecimal topo) {
		trechos.add(new TrechoMataJunta(x, base, topo, "INTERNA"));
		trechos.add(new TrechoMataJunta(x, base, topo, "EXTERNA"));
	}

	public static List<Vao> posicionarAberturas(List<Abertura> aberturas) {
		List<Vao> vaos = new ArrayList<>();
		BigDecimal inicioLegado = BigDecimal.ZERO;
		for (Abertura abertura : aberturas) {
			for (int indice = 0; indice < abertura.quantidade(); indice++) {
				BigDecimal inicio = abertura.possuiPosicaoInformada() ? abertura.inicioHorizontal() : inicioLegado;
				BigDecimal fim = inicio.add(abertura.largura());
				BigDecimal base = abertura.possuiPosicaoInformada() ? abertura.base() : BigDecimal.ZERO;
				vaos.add(new Vao(inicio, fim, base, base.add(abertura.altura())));
				if (!abertura.possuiPosicaoInformada()) inicioLegado = fim;
			}
		}
		return List.copyOf(vaos);
	}

	public static void validarVaosResolvidos(Parede parede, List<Abertura> aberturas) {
		List<Vao> vaos = posicionarAberturas(aberturas);
		for (Vao vao : vaos) {
			if (vao.inicio().signum() < 0 || vao.fim().compareTo(parede.comprimento()) > 0
				|| vao.base().signum() < 0 || vao.topo().compareTo(parede.altura()) > 0) {
				throw new AnaliseGeometricaInvalidaException("Abertura de madeira fora dos limites da parede");
			}
		}
		for (int indice = 0; indice < vaos.size(); indice++) {
			for (int outro = indice + 1; outro < vaos.size(); outro++) {
				Vao a = vaos.get(indice);
				Vao b = vaos.get(outro);
				if (a.inicio().compareTo(b.fim()) < 0 && a.fim().compareTo(b.inicio()) > 0
					&& a.base().compareTo(b.topo()) < 0 && a.topo().compareTo(b.base()) > 0) {
					throw new AnaliseGeometricaInvalidaException(
						"Aberturas de madeira resolvidas não podem se sobrepor; posicione cada vão explicitamente");
				}
			}
		}
	}

	public record Vao(BigDecimal inicio, BigDecimal fim, BigDecimal base, BigDecimal topo) { }

	public record TrechoMataJunta(BigDecimal x, BigDecimal base, BigDecimal topo, String face) { }
}
