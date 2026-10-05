package io.github.ralfdomingues.structify.dominio.viga;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Compara a carga de uma faixa de 1 m da laje com um perfil interno de flexao simples. */
public final class CalculadoraResistenciaLajeConcreto {
	private static final BigDecimal GAMMA_C = new BigDecimal("1.4");
	private static final BigDecimal GAMMA_S = new BigDecimal("1.15");
	private static final BigDecimal FYK_MPA = new BigDecimal("500");
	private static final BigDecimal ALFA_C = new BigDecimal("0.85");
	private static final BigDecimal LAMBDA = new BigDecimal("0.8");
	private static final BigDecimal LARGURA_FAIXA_MM = new BigDecimal("1000");
	private static final BigDecimal COBRIMENTO_MM = new BigDecimal("20");
	private static final BigDecimal ESPACAMENTO_MM = new BigDecimal("200");
	private static final List<BigDecimal> DIAMETROS_MM = List.of(
		new BigDecimal("6.3"), new BigDecimal("8"), new BigDecimal("10"), new BigDecimal("12.5"));
	private static final int ESCALA = 10;

	public ResultadoLimiteCarga calcular(BigDecimal espessuraM, BigDecimal fckMPa, BigDecimal vaoM,
		BigDecimal pesoProprioKNM2, BigDecimal permanenteAdicionalKNM2, BigDecimal variavelKNM2) {
		validarPositivo(espessuraM, "Espessura");
		validarPositivo(fckMPa, "fck");
		validarPositivo(vaoM, "Vão da faixa");
		validarNaoNegativo(pesoProprioKNM2, "Peso próprio");
		validarNaoNegativo(permanenteAdicionalKNM2, "Carga permanente adicional");
		validarNaoNegativo(variavelKNM2, "Carga variável");
		if (!fckAdmitido(fckMPa)) return incompleto("O perfil foi delimitado às classes C20 a C50, em intervalos de 5 MPa.");

		BigDecimal h = espessuraM.multiply(new BigDecimal("1000"));
		BigDecimal fcd = fckMPa.divide(GAMMA_C, ESCALA, RoundingMode.HALF_UP);
		BigDecimal fyd = FYK_MPA.divide(GAMMA_S, ESCALA, RoundingMode.HALF_UP);
		BigDecimal asMin = LARGURA_FAIXA_MM.multiply(h).multiply(taxaMinima(fckMPa));
		Candidato escolhido = null;
		for (BigDecimal phi : DIAMETROS_MM) {
			BigDecimal areaBarra = BigDecimal.valueOf(Math.PI).multiply(phi.pow(2))
				.divide(new BigDecimal("4"), ESCALA, RoundingMode.HALF_UP);
			BigDecimal areaAco = areaBarra.multiply(LARGURA_FAIXA_MM)
				.divide(ESPACAMENTO_MM, ESCALA, RoundingMode.HALF_UP);
			if (areaAco.compareTo(asMin) < 0) continue;
			BigDecimal d = h.subtract(COBRIMENTO_MM)
				.subtract(phi.divide(new BigDecimal("2"), ESCALA, RoundingMode.HALF_UP));
			if (d.signum() <= 0) continue;
			BigDecimal x = areaAco.multiply(fyd).divide(
				ALFA_C.multiply(fcd).multiply(LAMBDA).multiply(LARGURA_FAIXA_MM),
				ESCALA, RoundingMode.HALF_UP);
			if (x.divide(d, ESCALA, RoundingMode.HALF_UP).compareTo(new BigDecimal("0.45")) > 0) continue;
			BigDecimal mrd = areaAco.multiply(fyd).multiply(d.subtract(x.multiply(new BigDecimal("0.4"))))
				.divide(new BigDecimal("1000000"), ESCALA, RoundingMode.HALF_UP);
			escolhido = new Candidato(phi, mrd);
			break;
		}
		if (escolhido == null) return incompleto("A faixa de 1 m não acomoda o perfil interno mínimo adotado.");

		BigDecimal qd = pesoProprioKNM2.multiply(new BigDecimal("1.35"))
			.add(permanenteAdicionalKNM2.multiply(new BigDecimal("1.50")))
			.add(variavelKNM2.multiply(new BigDecimal("1.50")));
		BigDecimal solicitante = qd.multiply(vaoM);
		BigDecimal limite = escolhido.mrd.multiply(new BigDecimal("8"))
			.divide(vaoM, ESCALA, RoundingMode.HALF_UP);
		return new ResultadoLimiteCarga("CALCULADO_COMPARAVEL", solicitante, limite,
			limite.compareTo(solicitante) >= 0,
			"FAIXA_1M_C" + fckMPa.stripTrailingZeros().toPlainString() + "_CA50_Ø"
				+ escolhido.phi.stripTrailingZeros().toPlainString() + "_CADA_20CM",
			"ABNT NBR 6118:2023 + Emenda 1:2026, 17.2 e 19.3.3; ABNT NBR 8681:2003, versão corrigida 2004.",
			"Faixa didática de 1 m, unidirecional e biapoiada; armadura inferior CA-50 a cada 20 cm, escolhida pela armadura mínima e pela geometria, sem depender da carga aplicada. "
				+ "Limite de flexão simples; não verifica punção, cortante, flecha, fissuração, armadura superior, continuidade, apoio ou segurança global.");
	}

	private ResultadoLimiteCarga incompleto(String motivo) {
		return new ResultadoLimiteCarga("DADOS_INSUFICIENTES", null, null, false,
			"FAIXA_1M_LAJE_CA50_CADA_20CM", "ABNT NBR 6118:2023 + Emenda 1:2026, 17.2 e 19.3.3.", motivo);
	}

	private static BigDecimal taxaMinima(BigDecimal fck) {
		return switch (fck.intValueExact()) {
			case 20, 25, 30 -> new BigDecimal("0.00150");
			case 35 -> new BigDecimal("0.00164");
			case 40 -> new BigDecimal("0.00179");
			case 45 -> new BigDecimal("0.00194");
			case 50 -> new BigDecimal("0.00208");
			default -> throw new IllegalArgumentException("Classe fck sem taxa mínima tabulada");
		};
	}

	private static boolean fckAdmitido(BigDecimal fck) {
		return fck.stripTrailingZeros().scale() <= 0 && fck.intValue() >= 20
			&& fck.intValue() <= 50 && fck.intValue() % 5 == 0;
	}

	private static void validarPositivo(BigDecimal valor, String nome) {
		if (valor == null || valor.signum() <= 0) throw new IllegalArgumentException(nome + " deve ser positivo");
	}

	private static void validarNaoNegativo(BigDecimal valor, String nome) {
		if (valor == null || valor.signum() < 0) throw new IllegalArgumentException(nome + " deve ser não negativo");
	}

	private record Candidato(BigDecimal phi, BigDecimal mrd) { }
}
