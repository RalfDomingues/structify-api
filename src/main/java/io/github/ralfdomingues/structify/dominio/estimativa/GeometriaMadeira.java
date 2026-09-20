package io.github.ralfdomingues.structify.dominio.estimativa;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Geometria comum aos quantitativos e ao peso próprio da composição de madeira. */
public final class GeometriaMadeira {
	private static final BigDecimal MODULO_TABUA = new BigDecimal("0.22");
	private static final BigDecimal DUAS_FACES = new BigDecimal("2");

	private GeometriaMadeira() { }

	public static BigDecimal metrosMataJuntas(Parede parede, List<Abertura> aberturas) {
		List<Vao> vaos = posicionarAberturas(aberturas);
		BigDecimal metrosPorFace = BigDecimal.ZERO;
		for (BigDecimal x = MODULO_TABUA; x.compareTo(parede.comprimento()) < 0; x = x.add(MODULO_TABUA)) {
			metrosPorFace = metrosPorFace.add(parede.altura().subtract(alturaAbertaNaPosicao(vaos, x)));
		}
		return metrosPorFace.multiply(DUAS_FACES);
	}

	private static BigDecimal alturaAbertaNaPosicao(List<Vao> vaos, BigDecimal x) {
		List<Vao> interceptados = vaos.stream()
			.filter(vao -> x.compareTo(vao.inicio()) > 0 && x.compareTo(vao.fim()) < 0)
			.sorted(Comparator.comparing(Vao::base))
			.toList();
		BigDecimal altura = BigDecimal.ZERO;
		BigDecimal fimAnterior = BigDecimal.ZERO;
		for (Vao vao : interceptados) {
			BigDecimal inicioVisivel = vao.base().max(fimAnterior);
			if (vao.topo().compareTo(inicioVisivel) > 0) {
				altura = altura.add(vao.topo().subtract(inicioVisivel));
			}
			fimAnterior = fimAnterior.max(vao.topo());
		}
		return altura;
	}

	private static List<Vao> posicionarAberturas(List<Abertura> aberturas) {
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
		return vaos;
	}

	private record Vao(BigDecimal inicio, BigDecimal fim, BigDecimal base, BigDecimal topo) { }
}
