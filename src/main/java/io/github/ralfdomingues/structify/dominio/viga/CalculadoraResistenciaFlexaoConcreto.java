package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Dimensiona uma armadura inferior proposta e calcula a resistencia da secao retangular em flexao simples. */
public final class CalculadoraResistenciaFlexaoConcreto {
	private static final BigDecimal GAMMA_CONCRETO = new BigDecimal("1.4");
	private static final BigDecimal GAMMA_ACO = new BigDecimal("1.15");
	private static final BigDecimal FYK_MPA = new BigDecimal("500");
	private static final BigDecimal COBRIMENTO_MM = new BigDecimal("30"); // perfil interno CAA II, NBR 6118:2023 Tabela 7.2
	private static final BigDecimal ESTRIBO_MM = new BigDecimal("6.3");
	private static final BigDecimal AGREGADO_MAX_MM = new BigDecimal("19");
	private static final BigDecimal ESPACAMENTO_MIN_MM = new BigDecimal("22.8"); // max(20 mm, phi, 1.2 x agregado)
	private static final BigDecimal LAMBDA = new BigDecimal("0.8");
	private static final BigDecimal ALFA_C = new BigDecimal("0.85");
	private static final List<BigDecimal> DIAMETROS_MM = List.of(new BigDecimal("8"), new BigDecimal("10"),
		new BigDecimal("12.5"), new BigDecimal("16"), new BigDecimal("20"), new BigDecimal("25"), new BigDecimal("32"));
	private static final int ESCALA = 8;

	public Resultado calcular(BigDecimal larguraM, BigDecimal alturaM, BigDecimal fckMPa,
		BigDecimal momentoPermanenteEstruturalKNm, BigDecimal momentoPermanenteOutrosKNm,
		BigDecimal momentoVariavelKNm) {
		return calcular(larguraM, alturaM, fckMPa, momentoPermanenteEstruturalKNm,
			momentoPermanenteOutrosKNm, momentoVariavelKNm, null);
	}

	public Resultado calcular(BigDecimal larguraM, BigDecimal alturaM, BigDecimal fckMPa,
		BigDecimal momentoPermanenteEstruturalKNm, BigDecimal momentoPermanenteOutrosKNm,
		BigDecimal momentoVariavelKNm, BigDecimal vaoM) {
		if (larguraM == null || alturaM == null || fckMPa == null
			|| larguraM.signum() <= 0 || alturaM.signum() <= 0 || fckMPa.signum() <= 0) {
			throw new IllegalArgumentException("Geometria e fck devem ser positivos");
		}
		for (BigDecimal momento : new BigDecimal[] {momentoPermanenteEstruturalKNm,
			momentoPermanenteOutrosKNm, momentoVariavelKNm}) {
			if (momento == null || momento.signum() < 0) throw new IllegalArgumentException("Momentos caracteristicos devem ser nao negativos");
		}
		if (!fckAdmitido(fckMPa)) return incompleto("O perfil foi delimitado para classes C20 a C50, em intervalos normativos de 5 MPa.");

		BigDecimal md = momentoPermanenteEstruturalKNm.multiply(new BigDecimal("1.35"))
			.add(momentoPermanenteOutrosKNm.multiply(new BigDecimal("1.50")))
			.add(momentoVariavelKNm.multiply(new BigDecimal("1.50")));
		BigDecimal b = larguraM.multiply(new BigDecimal("1000"));
		BigDecimal h = alturaM.multiply(new BigDecimal("1000"));
		BigDecimal fcd = fckMPa.divide(GAMMA_CONCRETO, ESCALA, RoundingMode.HALF_UP);
		BigDecimal fyd = FYK_MPA.divide(GAMMA_ACO, ESCALA, RoundingMode.HALF_UP);
		BigDecimal asMin = b.multiply(h).multiply(taxaMinima(fckMPa));
		List<Candidato> candidatos = new ArrayList<>();

		for (BigDecimal phi : DIAMETROS_MM) {
			BigDecimal larguraUtil = b.subtract(COBRIMENTO_MM.add(ESTRIBO_MM).multiply(BigDecimal.valueOf(2)));
			BigDecimal larguraEntreEixosDisponivel = larguraUtil.subtract(phi);
			int barrasPorCamada = larguraEntreEixosDisponivel.add(ESPACAMENTO_MIN_MM)
				.divide(phi.add(ESPACAMENTO_MIN_MM), 0, RoundingMode.FLOOR).intValue();
			if (barrasPorCamada < 2) continue;
			BigDecimal areaBarra = BigDecimal.valueOf(Math.PI).multiply(phi.pow(2))
				.divide(BigDecimal.valueOf(4), ESCALA, RoundingMode.HALF_UP);
			BigDecimal espacamentoVertical = new BigDecimal("20").max(phi)
				.max(AGREGADO_MAX_MM.multiply(new BigDecimal("0.5")));
			BigDecimal passoCamada = phi.add(espacamentoVertical);
			int maxCamadas = h.subtract(COBRIMENTO_MM.multiply(BigDecimal.valueOf(2)))
				.divide(passoCamada, 0, RoundingMode.FLOOR).intValue();
			for (int quantidade = 2; quantidade <= barrasPorCamada * Math.max(1, maxCamadas); quantidade++) {
				BigDecimal as = areaBarra.multiply(BigDecimal.valueOf(quantidade));
				if (as.compareTo(asMin) < 0) continue;
				int camadas = (quantidade + barrasPorCamada - 1) / barrasPorCamada;
				BigDecimal ultimaCamadaCentro = COBRIMENTO_MM.add(ESTRIBO_MM).add(phi.divide(BigDecimal.valueOf(2), ESCALA, RoundingMode.HALF_UP))
					.add(passoCamada.multiply(BigDecimal.valueOf(camadas - 1)));
				if (ultimaCamadaCentro.add(phi.divide(BigDecimal.valueOf(2), ESCALA, RoundingMode.HALF_UP))
					.compareTo(h.subtract(COBRIMENTO_MM)) > 0) continue;
				BigDecimal dEfetivo = profundidadeEfetiva(h, phi, quantidade, barrasPorCamada, passoCamada, as);
				BigDecimal x = as.multiply(fyd).divide(ALFA_C.multiply(fcd).multiply(LAMBDA).multiply(b),
					ESCALA, RoundingMode.HALF_UP);
				if (x.divide(dEfetivo, ESCALA, RoundingMode.HALF_UP).compareTo(new BigDecimal("0.45")) > 0) continue;
				BigDecimal mrd = as.multiply(fyd).multiply(dEfetivo.subtract(x.multiply(new BigDecimal("0.4"))))
					.divide(new BigDecimal("1000000"), ESCALA, RoundingMode.HALF_UP);
				// O perfil de referência é fixo: menor armadura normativa que cabe na seção,
				// independente da carga aplicada. Assim a capacidade não é fabricada pela solicitação.
				candidatos.add(new Candidato(phi, quantidade, camadas, as, dEfetivo, x, mrd));
			}
		}
		return candidatos.stream().min((a, b1) -> a.area.compareTo(b1.area))
			.map(c -> new Resultado("CALCULADO_COMPARAVEL", "PERFIL_PROPOSTO_CA50_CAAII",
				md, c.momentoResistente, c.area, c.diametro, c.quantidade, c.camadas,
				c.profundidadeEfetiva, fcd, fyd, asMin, c.neutralAxis,
				c.momentoResistente.compareTo(md) >= 0,
				vaoM == null ? null : equivalenteTotalKN(md, vaoM),
				vaoM == null ? null : equivalenteTotalKN(c.momentoResistente, vaoM),
				"ABNT NBR 6118:2023 + Emenda 1:2026, 17.2.1–17.2.2, 17.3.5.2.1, Tabela 17.3 e Tabela 7.2; ABNT NBR 8681:2003, versão corrigida 2004, Tabelas 1 e 4.",
				"Armadura inferior proposta pelo sistema: CA-50; cobrimento 30 mm (CAA II); estribo 6,3 mm; agregado 19 mm. "
					+ "Espacamentos minimos entre barras: horizontal max(20 mm, diametro, 1,2 x agregado); vertical max(20 mm, diametro, 0,5 x agregado). "
					+ "Combinação normal adotada: peso próprio estrutural 1,35; outras ações permanentes 1,50; variáveis 1,50. "
					+ "Verifica seção retangular em flexão simples; nao representa armadura instalada e nao verifica cortante, ancoragem, fissuração, flecha, estabilidade ou segurança global."))
			.orElseGet(() -> incompleto("A seção não acomoda uma armadura CA-50 proposta em camadas inferiores que satisfaça resistência, ductilidade e armadura mínima sob o perfil interno adotado."));
	}

	private static BigDecimal profundidadeEfetiva(BigDecimal h, BigDecimal phi, int n,
		int barrasPorCamada, BigDecimal passo, BigDecimal asTotal) {
		BigDecimal centroPrimeira = COBRIMENTO_MM.add(ESTRIBO_MM).add(phi.divide(BigDecimal.valueOf(2), ESCALA, RoundingMode.HALF_UP));
		BigDecimal somaAreaDistancia = BigDecimal.ZERO;
		int restantes = n;
		int camada = 0;
		while (restantes > 0) {
			int nestaCamada = Math.min(restantes, barrasPorCamada);
			BigDecimal areaCamada = BigDecimal.valueOf(Math.PI).multiply(phi.pow(2))
				.divide(BigDecimal.valueOf(4), ESCALA, RoundingMode.HALF_UP)
				.multiply(BigDecimal.valueOf(nestaCamada));
			BigDecimal dCamada = h.subtract(centroPrimeira.add(passo.multiply(BigDecimal.valueOf(camada))));
			somaAreaDistancia = somaAreaDistancia.add(areaCamada.multiply(dCamada));
			restantes -= nestaCamada;
			camada++;
		}
		return somaAreaDistancia.divide(asTotal, ESCALA, RoundingMode.HALF_UP);
	}

	private static BigDecimal taxaMinima(BigDecimal fck) {
		return switch (fck.intValueExact()) {
			case 20, 25, 30 -> new BigDecimal("0.00150");
			case 35 -> new BigDecimal("0.00164");
			case 40 -> new BigDecimal("0.00179");
			case 45 -> new BigDecimal("0.00194");
			case 50 -> new BigDecimal("0.00208");
			default -> throw new IllegalArgumentException("Classe fck sem taxa normativa tabulada no perfil");
		};
	}

	private static boolean fckAdmitido(BigDecimal fck) {
		return fck.stripTrailingZeros().scale() <= 0 && fck.intValue() >= 20 && fck.intValue() <= 50
			&& fck.intValue() % 5 == 0;
	}

	private Resultado incompleto(String motivo) {
		return new Resultado("DADOS_INSUFICIENTES", "PERFIL_PROPOSTO_CA50_CAAII", null, null,
			null, null, null, null, null, null, null, null, null, false, null, null,
			"ABNT NBR 6118:2023 + Emenda 1:2026, perfil interno de flexão.", motivo);
	}

	private record Candidato(BigDecimal diametro, int quantidade, int camadas, BigDecimal area,
		BigDecimal profundidadeEfetiva, BigDecimal neutralAxis, BigDecimal momentoResistente) { }

	public record Resultado(String estado, String perfil, BigDecimal momentoSolicitanteKNm,
		BigDecimal momentoResistenteKNm, BigDecimal areaAcoMm2, BigDecimal diametroBarrasMm,
		Integer quantidadeBarras, Integer camadas, BigDecimal profundidadeEfetivaMm,
		BigDecimal fcdMPa, BigDecimal fydMPa, BigDecimal areaMinimaMm2,
		BigDecimal profundidadeLinhaNeutraMm, boolean secaoAtende,
		BigDecimal cargaSolicitanteEquivalenteKN, BigDecimal limiteCargaEquivalenteKN,
		String fonte, String limitacoes) { }

	private static BigDecimal equivalenteTotalKN(BigDecimal momentoKNm, BigDecimal vaoM) {
		if (vaoM.signum() <= 0) throw new IllegalArgumentException("Vão deve ser positivo");
		return momentoKNm.multiply(new BigDecimal("8")).divide(vaoM, ESCALA, RoundingMode.HALF_UP);
	}
}
