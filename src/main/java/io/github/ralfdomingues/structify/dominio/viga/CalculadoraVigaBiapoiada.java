package io.github.ralfdomingues.structify.dominio.viga;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * VIGA-GEO-001 e VIGA-CARGA-001. Fontes: Melo (2013), p. 28-38;
 * ABNT NBR 6118:2023, 13.2.2; ABNT NBR 6120:2019, 5.2, 5.3 e Tabela 1.
 * Recorte: viga retangular de concreto armado, tramo biapoiado e carga uniformemente distribuida.
 */
public class CalculadoraVigaBiapoiada {

	private static final BigDecimal DEZ = new BigDecimal("10");
	private static final BigDecimal MODULO_ALTURA = new BigDecimal("0.05");
	private static final BigDecimal PESO_ESPECIFICO_CONCRETO_ARMADO = new BigDecimal("25");

	public ResultadoViga calcular(EntradaViga entrada, BigDecimal acaoLinearParede) {
		validarLaje(entrada);

		BigDecimal alturaSemArredondamento = entrada.vao().divide(DEZ, 8, RoundingMode.HALF_UP);
		BigDecimal alturaAdotada = alturaSemArredondamento
			.divide(MODULO_ALTURA, 0, RoundingMode.CEILING)
			.multiply(MODULO_ALTURA)
			.setScale(2, RoundingMode.UNNECESSARY);

		List<ParcelaCargaViga> parcelas = new ArrayList<>();
		BigDecimal pesoProprio = entrada.largura().multiply(alturaAdotada).multiply(PESO_ESPECIFICO_CONCRETO_ARMADO);
		parcelas.add(new ParcelaCargaViga("PESO_PROPRIO_VIGA", "Peso próprio da viga", pesoProprio,
			"kN/m", "q_pp = largura x altura adotada x 25 kN/m³"));
		parcelas.add(new ParcelaCargaViga("PAREDE", "Peso próprio da vedação", acaoLinearParede,
			"kN/m", "q_PAR fornecida pela análise da parede"));

		BigDecimal cargaLajeLinear = BigDecimal.ZERO;
		if (entrada.cargaLajePorArea() != null) {
			cargaLajeLinear = entrada.cargaLajePorArea().multiply(entrada.areaInfluenciaLaje())
				.divide(entrada.vao(), 8, RoundingMode.HALF_UP);
			parcelas.add(new ParcelaCargaViga("LAJE", "Carga distribuída da laje", cargaLajeLinear,
				"kN/m", "q_RL = carga por área x área de influência / vão"));
		}

		BigDecimal cargaAdicional = entrada.cargaAdicionalLinear() == null ? BigDecimal.ZERO : entrada.cargaAdicionalLinear();
		if (entrada.cargaAdicionalLinear() != null) {
			parcelas.add(new ParcelaCargaViga("ADICIONAL", "Carga adicional informada", cargaAdicional,
				"kN/m", "valor característico linear informado pelo usuário"));
		}

		BigDecimal cargaTotal = pesoProprio.add(acaoLinearParede).add(cargaLajeLinear).add(cargaAdicional);
		BigDecimal momento = cargaTotal.multiply(entrada.vao().pow(2)).divide(new BigDecimal("8"), 8, RoundingMode.HALF_UP);
		BigDecimal cortante = cargaTotal.multiply(entrada.vao()).divide(new BigDecimal("2"), 8, RoundingMode.HALF_UP);

		return new ResultadoViga(
			"VIGA-GEO-001", "VIGA-CARGA-001", entrada.vao(), entrada.largura(),
			alturaSemArredondamento, alturaAdotada, entrada.fck(), List.copyOf(parcelas),
			cargaTotal, momento, cortante, cortante, cortante, "NAO_VERIFICADO",
			"h = vão / 10, arredondada para o próximo múltiplo de 0,05 m; "
				+ "q_total,k = soma das parcelas; M_k = q_total,k x L² / 8; V_k = R_A,k = R_B,k = q_total,k x L / 2",
			"Melo (2013), p. 28-38; ABNT NBR 6118:2023, 13.2.2; ABNT NBR 6120:2019, 5.2, 5.3 e Tabela 1",
			"Estimativa preliminar para um único tramo biapoiado com cargas uniformemente distribuídas. "
				+ "Os esforços são característicos; não há combinação ELU/ELS nem verificação resistente."
		);
	}

	private void validarLaje(EntradaViga entrada) {
		boolean possuiCarga = entrada.cargaLajePorArea() != null;
		boolean possuiArea = entrada.areaInfluenciaLaje() != null;
		if (possuiCarga != possuiArea) {
			throw new AnaliseGeometricaInvalidaException(
				"Carga da laje e área de influência devem ser informadas em conjunto"
			);
		}
	}
}
