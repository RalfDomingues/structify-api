package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

/** Procura o perfil mínimo de armadura que cabe na seção e satisfaz os limites geométricos adotados. */
final class BuscadorArmaduraFlexaoConcreto {
	private static final BigDecimal LAMBDA = new BigDecimal("0.8");
	private static final BigDecimal ALFA_C = new BigDecimal("0.85");
	private static final int ESCALA = 8;
	private final ArranjadorArmaduraFlexao arranjador = new ArranjadorArmaduraFlexao();

	Optional<Candidato> buscar(BigDecimal largura, BigDecimal altura, BigDecimal fcd,
		BigDecimal fyd, BigDecimal areaMinima) {
		List<Candidato> candidatos = arranjador.gerar(largura, altura, areaMinima).stream()
			.map(arranjo -> {
				BigDecimal as = arranjo.area();
				BigDecimal dEfetivo = arranjo.profundidadeEfetiva();
				BigDecimal x = as.multiply(fyd).divide(ALFA_C.multiply(fcd).multiply(LAMBDA).multiply(largura),
					ESCALA, RoundingMode.HALF_UP);
				if (x.divide(dEfetivo, ESCALA, RoundingMode.HALF_UP).compareTo(new BigDecimal("0.45")) > 0) return null;
				BigDecimal mrd = as.multiply(fyd).multiply(dEfetivo.subtract(x.multiply(new BigDecimal("0.4"))))
					.divide(new BigDecimal("1000000"), ESCALA, RoundingMode.HALF_UP);
				// O perfil é fixo e independente da carga aplicada.
				return new Candidato(arranjo.diametro(), arranjo.quantidade(), arranjo.camadas(),
					as, dEfetivo, x, mrd);
			}).filter(java.util.Objects::nonNull).toList();
		return candidatos.stream().min((a, b) -> a.area().compareTo(b.area()));
	}

	record Candidato(BigDecimal diametro, int quantidade, int camadas, BigDecimal area,
		BigDecimal profundidadeEfetiva, BigDecimal neutralAxis, BigDecimal momentoResistente) { }
}
