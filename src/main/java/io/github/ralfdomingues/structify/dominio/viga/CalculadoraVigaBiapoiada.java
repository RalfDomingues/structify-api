package io.github.ralfdomingues.structify.dominio.viga;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import java.math.BigDecimal;
import java.util.Map;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga;

/**
 * VIGA-GEO-001 e VIGA-CARGA-001. Fontes: Melo (2013), p. 28-38;
 * ABNT NBR 6118:2023, 13.2.2; ABNT NBR 6120:2019, 5.2, 5.3 e Tabela 1.
 * Recorte: viga retangular de concreto armado, tramo biapoiado e carga uniformemente distribuida.
 */
public class CalculadoraVigaBiapoiada {

	private static final BigDecimal DEZ = new BigDecimal("10");
	private static final BigDecimal MODULO_ALTURA = new BigDecimal("0.05");
	private static final BigDecimal PESO_ESPECIFICO_CONCRETO_ARMADO = new BigDecimal("25");
	private static final BigDecimal LARGURA_MINIMA_VIGA = new BigDecimal("0.12");
	private static final BigDecimal LARGURA_MAXIMA_BUSCA_AUTOMATICA = new BigDecimal("2.00");
	private static final Map<String, BigDecimal> SOBRECARGAS = Map.of(
		"RESIDENCIAL_GERAL", new BigDecimal("1.5"), "SERVICO_LAVANDERIA", new BigDecimal("2.0"),
		"VARANDA", new BigDecimal("2.5"), "COBERTURA_MANUTENCAO", new BigDecimal("1.0"));

	public ResultadoViga calcular(EntradaViga entrada, BigDecimal acaoLinearParede, BigDecimal vao) {
		if (entrada.largura() != null) return calcularComLargura(entrada, acaoLinearParede, vao);

		int larguraMinimaCm = LARGURA_MINIMA_VIGA.movePointRight(2).intValueExact();
		int larguraMaximaCm = LARGURA_MAXIMA_BUSCA_AUTOMATICA.movePointRight(2).intValueExact();
		ResultadoViga resultadoMinimo = calcularComLargura(comLargura(entrada,
			BigDecimal.valueOf(larguraMinimaCm, 2)), acaoLinearParede, vao);
		if (secaoAtende(resultadoMinimo)) return comMemoriaLarguraAutomatica(resultadoMinimo);

		int larguraInsuficienteCm = larguraMinimaCm;
		int larguraSuficienteCm = -1;
		ResultadoViga maiorSecaoTentada = resultadoMinimo;
		for (int larguraCm = larguraMinimaCm * 2; larguraCm <= larguraMaximaCm;
			larguraCm = Math.min(larguraMaximaCm, larguraCm * 2)) {
			maiorSecaoTentada = calcularComLargura(comLargura(entrada, BigDecimal.valueOf(larguraCm, 2)),
				acaoLinearParede, vao);
			if (secaoAtende(maiorSecaoTentada)) {
				larguraSuficienteCm = larguraCm;
				break;
			}
			larguraInsuficienteCm = larguraCm;
			if (larguraCm == larguraMaximaCm) break;
		}
		if (larguraSuficienteCm < 0) return comMemoriaLarguraAutomatica(maiorSecaoTentada);

		while (larguraSuficienteCm - larguraInsuficienteCm > 1) {
			int larguraTesteCm = (larguraSuficienteCm + larguraInsuficienteCm) / 2;
			ResultadoViga resultadoTeste = calcularComLargura(comLargura(entrada,
				BigDecimal.valueOf(larguraTesteCm, 2)), acaoLinearParede, vao);
			if (secaoAtende(resultadoTeste)) larguraSuficienteCm = larguraTesteCm;
			else larguraInsuficienteCm = larguraTesteCm;
		}
		ResultadoViga resultadoFinal = calcularComLargura(comLargura(entrada,
			BigDecimal.valueOf(larguraSuficienteCm, 2)), acaoLinearParede, vao);
		return comMemoriaLarguraAutomatica(resultadoFinal);
	}

	private boolean secaoAtende(ResultadoViga resultado) {
		return resultado.resistenciaFlexao() != null && resultado.resistenciaFlexao().secaoAtende();
	}

	private EntradaViga comLargura(EntradaViga entrada, BigDecimal largura) {
		return new EntradaViga(largura, entrada.fck(), entrada.cargaLajePorArea(), entrada.areaInfluenciaLaje(),
			entrada.vaoLaje(), entrada.espessuraLaje(), entrada.tipoUsoLaje(), entrada.sobrecargaPersonalizadaLaje(),
			entrada.cargaAdicionalLinear(), entrada.naturezaCargaAdicional());
	}

	private ResultadoViga comMemoriaLarguraAutomatica(ResultadoViga resultado) {
		boolean secaoAtende = resultado.resistenciaFlexao() != null && resultado.resistenciaFlexao().secaoAtende();
		String memoria = resultado.memoriaCalculo() + (secaoAtende
			? ". A largura foi selecionada automaticamente como a menor seção, a partir de 12 cm com resolução de 1 cm, "
				+ "cuja resistência preliminar à flexão atende ao momento solicitante."
			: ". A busca automática não encontrou, até 2,00 m, uma seção cuja resistência preliminar à flexão atenda "
				+ "ao momento solicitante; é exibida a maior seção avaliada para comparação.");
		String limitacoes = resultado.limitacoes() + " A busca automática avalia larguras até 2,00 m; se a seção máxima não atende, "
			+ "o resultado mantém a comparação desfavorável. A largura é pré-dimensionada somente pela flexão simples do perfil existente; "
			+ "não verifica cisalhamento, ligações, flecha, fissuração ou estabilidade global.";
		return new ResultadoViga(resultado.codigoRegraGeometrica(), resultado.codigoRegraCarga(), resultado.vao(),
			resultado.largura(), resultado.alturaEstimadaSemArredondamento(), resultado.alturaAdotada(), resultado.fck(),
			resultado.parcelasCarga(), resultado.cargaCaracteristicaTotal(), resultado.momentoFletorCaracteristicoMaximo(),
			resultado.cortanteCaracteristicoMaximo(), resultado.reacaoApoioA(), resultado.reacaoApoioB(),
			resultado.avisoCargaLaje(), resultado.estadoVerificacaoEstrutural(), memoria, resultado.fonte(), limitacoes,
			resultado.resistenciaFlexao(), resultado.limiteCargaLaje());
	}

	private ResultadoViga calcularComLargura(EntradaViga entrada, BigDecimal acaoLinearParede, BigDecimal vao) {
		validarLaje(entrada);

		BigDecimal alturaSemArredondamento = vao.divide(DEZ, 8, RoundingMode.HALF_UP);
		BigDecimal alturaAdotada = alturaSemArredondamento
			.divide(MODULO_ALTURA, 0, RoundingMode.CEILING)
			.multiply(MODULO_ALTURA)
			.setScale(2, RoundingMode.UNNECESSARY);

		List<ParcelaCargaViga> parcelas = new ArrayList<>();
		BigDecimal pesoProprio = entrada.largura().multiply(alturaAdotada).multiply(PESO_ESPECIFICO_CONCRETO_ARMADO);
		parcelas.add(new ParcelaCargaViga("PESO_PROPRIO_VIGA", "Peso próprio da viga", pesoProprio,
			"kN/m", "PERMANENTE", "q_pp = largura x altura adotada x 25 kN/m³"));
		parcelas.add(new ParcelaCargaViga("PAREDE", "Peso próprio da vedação", acaoLinearParede,
			"kN/m", "PERMANENTE", "q_PAR fornecida pela análise da parede"));

		BigDecimal cargaLajeLinear = BigDecimal.ZERO;
		ResultadoLimiteCarga limiteCargaLaje = null;
		String avisoCargaLaje = null;
		if (entrada.areaInfluenciaLaje() != null) {
			BigDecimal pesoCalculado = entrada.espessuraLaje() == null ? null
				: entrada.espessuraLaje().multiply(PESO_ESPECIFICO_CONCRETO_ARMADO);
			BigDecimal cargaPermanente = entrada.cargaLajePorArea() != null
				? entrada.cargaLajePorArea() : pesoCalculado;
			if (pesoCalculado != null) cargaPermanente = cargaPermanente.max(pesoCalculado);
			BigDecimal sobrecargaUso = entrada.tipoUsoLaje() == null ? BigDecimal.ZERO
				: "PERSONALIZADO".equals(entrada.tipoUsoLaje())
					? entrada.sobrecargaPersonalizadaLaje() : SOBRECARGAS.get(entrada.tipoUsoLaje());
			BigDecimal cargaPorArea = cargaPermanente.add(sobrecargaUso);
			if (entrada.cargaLajePorArea() != null && pesoCalculado != null
				&& entrada.cargaLajePorArea().compareTo(pesoCalculado) < 0) {
				avisoCargaLaje = "A carga permanente conhecida é menor que o peso próprio calculado pela espessura. Revise o valor informado.";
			}
			BigDecimal fatorConversaoLinear = entrada.areaInfluenciaLaje().divide(vao, 8, RoundingMode.HALF_UP);
			BigDecimal pesoProprioLaje = pesoCalculado == null ? BigDecimal.ZERO : pesoCalculado;
			BigDecimal permanenteAdicionalLaje = cargaPermanente.subtract(pesoProprioLaje);
			if (entrada.espessuraLaje() != null) {
				BigDecimal vaoFaixaLaje = entrada.vaoLaje() == null
					? entrada.areaInfluenciaLaje().divide(vao, 8, RoundingMode.HALF_UP)
					: entrada.vaoLaje();
				limiteCargaLaje = new CalculadoraResistenciaLajeConcreto().calcular(entrada.espessuraLaje(),
					entrada.fck(), vaoFaixaLaje, pesoProprioLaje, permanenteAdicionalLaje, sobrecargaUso);
			}
			BigDecimal pesoProprioLajeLinear = pesoProprioLaje.multiply(fatorConversaoLinear);
			BigDecimal permanenteAdicionalLajeLinear = permanenteAdicionalLaje.multiply(fatorConversaoLinear);
			BigDecimal sobrecargaLinear = sobrecargaUso.multiply(fatorConversaoLinear);
			cargaLajeLinear = pesoProprioLajeLinear.add(permanenteAdicionalLajeLinear).add(sobrecargaLinear);
			if (pesoProprioLaje.signum() > 0) parcelas.add(new ParcelaCargaViga("LAJE_PESO_PROPRIO", "Peso próprio da laje", pesoProprioLajeLinear,
				"kN/m", "PERMANENTE", "q_G,laje,pp = espessura x 25 kN/m³ x área ligada à viga / vão"));
			if (permanenteAdicionalLaje.signum() > 0) parcelas.add(new ParcelaCargaViga("LAJE_PERMANENTE_ADICIONAL", "Carga permanente adicional da laje", permanenteAdicionalLajeLinear,
				"kN/m", "PERMANENTE", "Carga permanente total informada menos o peso próprio calculado, quando disponível; multiplicada pela área ligada à viga / vão."));
			if (sobrecargaUso.compareTo(BigDecimal.ZERO) > 0) {
				parcelas.add(new ParcelaCargaViga("LAJE_SOBRECARGA", "Sobrecarga de uso da laje", sobrecargaLinear,
					"kN/m", "VARIAVEL", "q_Q,laje = sobrecarga de uso x área ligada à viga / vão; sobrecarga = "
						+ sobrecargaUso + " kN/m²"));
			}
		}

		BigDecimal cargaAdicional = entrada.cargaAdicionalLinear() == null ? BigDecimal.ZERO : entrada.cargaAdicionalLinear();
		if (entrada.cargaAdicionalLinear() != null) {
			parcelas.add(new ParcelaCargaViga("ADICIONAL", "Outra carga distribuída ("
				+ ("PERMANENTE".equals(entrada.naturezaCargaAdicional()) ? "fixa" : "variável") + ")", cargaAdicional,
				"kN/m", entrada.naturezaCargaAdicional(), "valor característico linear informado pelo usuário; natureza: " + entrada.naturezaCargaAdicional()));
		}

		BigDecimal cargaTotal = pesoProprio.add(acaoLinearParede).add(cargaLajeLinear).add(cargaAdicional);
		BigDecimal momento = cargaTotal.multiply(vao.pow(2)).divide(new BigDecimal("8"), 8, RoundingMode.HALF_UP);
		BigDecimal cortante = cargaTotal.multiply(vao).divide(new BigDecimal("2"), 8, RoundingMode.HALF_UP);
		BigDecimal momentoPermanenteEstrutural = pesoProprio.multiply(vao.pow(2))
			.divide(new BigDecimal("8"), 8, RoundingMode.HALF_UP).add(parcelas.stream()
			.filter(p -> p.codigo().equals("LAJE_PESO_PROPRIO"))
			.map(p -> p.valor().multiply(vao.pow(2)).divide(new BigDecimal("8"), 8, RoundingMode.HALF_UP))
			.reduce(BigDecimal.ZERO, BigDecimal::add));
		BigDecimal momentoPermanenteOutros = parcelas.stream()
			.filter(p -> p.natureza().equals("PERMANENTE") && !p.codigo().equals("PESO_PROPRIO_VIGA") && !p.codigo().equals("LAJE_PESO_PROPRIO"))
			.map(p -> p.valor().multiply(vao.pow(2)).divide(new BigDecimal("8"), 8, RoundingMode.HALF_UP))
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal momentoVariavel = parcelas.stream().filter(p -> p.natureza().equals("VARIAVEL"))
			.map(p -> p.valor().multiply(vao.pow(2)).divide(new BigDecimal("8"), 8, RoundingMode.HALF_UP))
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		CalculadoraResistenciaFlexaoConcreto.Resultado resistencia = new CalculadoraResistenciaFlexaoConcreto()
			.calcular(entrada.largura(), alturaAdotada, entrada.fck(), momentoPermanenteEstrutural,
				momentoPermanenteOutros, momentoVariavel, vao);

		return new ResultadoViga(
			"VIGA-GEO-001", "VIGA-CARGA-001", vao, entrada.largura(),
			alturaSemArredondamento, alturaAdotada, entrada.fck(), List.copyOf(parcelas),
			cargaTotal, momento, cortante, cortante, cortante, avisoCargaLaje, "NAO_VERIFICADO",
			"h = vão / 10, arredondada para o próximo múltiplo de 0,05 m; "
				+ "q_total,k = soma das parcelas; M_k = q_total,k x L² / 8; V_k = R_A,k = R_B,k = q_total,k x L / 2",
			"Melo (2013), p. 28-38; ABNT NBR 6118:2023, 13.2.2; ABNT NBR 6120:2019, 5.2, 5.3 e Tabela 1",
			"Estimativa preliminar para um único tramo biapoiado com cargas uniformemente distribuídas. "
				+ "A armadura inferior é uma proposta interna para comparação de seção; não representa armadura executada nem verifica a peça/conjunto.",
			resistencia, limiteCargaLaje
		);
	}

	private void validarLaje(EntradaViga entrada) {
		boolean possuiArea = entrada.areaInfluenciaLaje() != null;
		boolean podeCalcular = entrada.cargaLajePorArea() != null || entrada.espessuraLaje() != null;
		if (possuiArea != podeCalcular) {
			throw new AnaliseGeometricaInvalidaException(
				"A área ligada à viga deve ser informada com a espessura ou a carga conhecida da laje"
			);
		}
		if (entrada.tipoUsoLaje() != null && !"PERSONALIZADO".equals(entrada.tipoUsoLaje()) && !SOBRECARGAS.containsKey(entrada.tipoUsoLaje())) {
			throw new AnaliseGeometricaInvalidaException("Tipo de uso da laje não reconhecido");
		}
		if ("PERSONALIZADO".equals(entrada.tipoUsoLaje()) && entrada.sobrecargaPersonalizadaLaje() == null)
			throw new AnaliseGeometricaInvalidaException("Informe a sobrecarga personalizada da laje");
		if (entrada.cargaAdicionalLinear() != null && !"PERMANENTE".equals(entrada.naturezaCargaAdicional())
			&& !"VARIAVEL".equals(entrada.naturezaCargaAdicional()))
			throw new AnaliseGeometricaInvalidaException("Informe se a outra carga distribuída é fixa ou variável");
	}
}
