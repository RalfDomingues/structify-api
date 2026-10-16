package io.github.ralfdomingues.structify.dominio.viga;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Calcula esforços característicos em tramos biapoiados com carga linear variável por trechos. */
public final class CalculadoraSolicitacoesVigaCompartilhada {
	private static final int ESCALA = 18;
	private static final BigDecimal DOIS = BigDecimal.valueOf(2);
	private static final BigDecimal TRES = BigDecimal.valueOf(3);
	private final CalculadoraTramo calculadoraTramo = new CalculadoraTramo();

	public List<ResultadoTramo> calcular(List<EntradaTramo> entradas) {
		if (entradas == null || entradas.isEmpty())
			throw new AnaliseGeometricaInvalidaException("Informe ao menos um tramo de viga compartilhada");
		return entradas.stream().map(this::calcular).toList();
	}

	private ResultadoTramo calcular(EntradaTramo entrada) {
		if (entrada == null || entrada.identificador() == null || entrada.identificador().isBlank())
			throw new AnaliseGeometricaInvalidaException("Identificador do tramo é obrigatório");
		if (entrada.comprimento() == null || entrada.comprimento().signum() <= 0)
			throw new AnaliseGeometricaInvalidaException("Comprimento do tramo deve ser positivo");
		validarTrechos(entrada);
		List<Carga> permanentes = entrada.trechos().stream().map(trecho ->
			new Carga(trecho.inicio(), trecho.fim(), trecho.permanenteInicio(), trecho.permanenteFim())).toList();
		List<Carga> variaveis = entrada.trechos().stream().map(trecho ->
			new Carga(trecho.inicio(), trecho.fim(), trecho.variavelInicio(), trecho.variavelFim())).toList();
		List<Carga> total = entrada.trechos().stream().map(trecho -> new Carga(trecho.inicio(), trecho.fim(),
			trecho.permanenteInicio().add(trecho.variavelInicio()),
			trecho.permanenteFim().add(trecho.variavelFim()))).toList();
		return new ResultadoTramo(entrada.identificador(), calculadoraTramo.calcular(entrada.comprimento(), permanentes),
			calculadoraTramo.calcular(entrada.comprimento(), variaveis),
			calculadoraTramo.calcular(entrada.comprimento(), total));
	}

	private void validarTrechos(EntradaTramo entrada) {
		if (entrada.trechos() == null || entrada.trechos().isEmpty())
			throw new AnaliseGeometricaInvalidaException("Informe o perfil de carga do tramo");
		BigDecimal proximaPosicao = BigDecimal.ZERO;
		for (TrechoCarga trecho : entrada.trechos()) {
			if (trecho == null || trecho.inicio() == null || trecho.fim() == null
				|| trecho.permanenteInicio() == null || trecho.permanenteFim() == null
				|| trecho.variavelInicio() == null || trecho.variavelFim() == null)
				throw new AnaliseGeometricaInvalidaException("Trechos de carga devem ter posições e ações completas");
			if (trecho.inicio().compareTo(proximaPosicao) != 0 || trecho.fim().compareTo(trecho.inicio()) <= 0)
				throw new AnaliseGeometricaInvalidaException("Trechos de carga devem ser contínuos, crescentes e sem sobreposição");
			if (trecho.permanenteInicio().signum() < 0 || trecho.permanenteFim().signum() < 0
				|| trecho.variavelInicio().signum() < 0 || trecho.variavelFim().signum() < 0)
				throw new AnaliseGeometricaInvalidaException("Ações lineares não podem ser negativas");
			proximaPosicao = trecho.fim();
		}
		if (proximaPosicao.compareTo(entrada.comprimento()) != 0)
			throw new AnaliseGeometricaInvalidaException("O perfil de carga deve cobrir todo o comprimento do tramo");
	}

	public record EntradaTramo(String identificador, BigDecimal comprimento, List<TrechoCarga> trechos) { }
	public record TrechoCarga(BigDecimal inicio, BigDecimal fim, BigDecimal permanenteInicio,
		BigDecimal permanenteFim, BigDecimal variavelInicio, BigDecimal variavelFim) { }
	public record Solicitacao(BigDecimal cargaTotal, BigDecimal reacaoA, BigDecimal reacaoB,
		BigDecimal momentoMaximo, BigDecimal cortanteMaximo) { }
	public record ResultadoTramo(String identificador, Solicitacao permanente,
		Solicitacao variavel, Solicitacao total) { }

	private record Carga(BigDecimal inicio, BigDecimal fim, BigDecimal qInicio, BigDecimal qFim) { }

	private static final class CalculadoraTramo {
		Solicitacao calcular(BigDecimal vao, List<Carga> cargas) {
			BigDecimal cargaTotal = BigDecimal.ZERO;
			BigDecimal primeiroMomento = BigDecimal.ZERO;
			for (Carga carga : cargas) {
				BigDecimal extensao = carga.fim().subtract(carga.inicio());
				BigDecimal resultante = extensao.multiply(carga.qInicio().add(carga.qFim()))
					.divide(DOIS, ESCALA, RoundingMode.HALF_UP);
				cargaTotal = cargaTotal.add(resultante);
				BigDecimal momentoLocal = carga.inicio().multiply(resultante).add(extensao.pow(2)
					.multiply(carga.qInicio().divide(DOIS, ESCALA, RoundingMode.HALF_UP)
						.add(carga.qFim().subtract(carga.qInicio()).divide(TRES, ESCALA, RoundingMode.HALF_UP))));
				primeiroMomento = primeiroMomento.add(momentoLocal);
			}
			BigDecimal reacaoB = primeiroMomento.divide(vao, ESCALA, RoundingMode.HALF_UP);
			BigDecimal reacaoA = cargaTotal.subtract(reacaoB);
			List<BigDecimal> pontos = new ArrayList<>(List.of(BigDecimal.ZERO, vao));
			for (Carga carga : cargas) {
				if (carga.inicio().signum() > 0) pontos.add(carga.inicio());
				if (carga.fim().compareTo(vao) < 0) pontos.add(carga.fim());
			}
			pontos = pontos.stream().distinct().sorted().toList();
			List<BigDecimal> raizes = new ArrayList<>();
			for (int indice = 1; indice < pontos.size(); indice++) {
				BigDecimal esquerda = pontos.get(indice - 1);
				BigDecimal direita = pontos.get(indice);
				BigDecimal cortanteEsquerda = cortante(reacaoA, cargas, esquerda);
				BigDecimal cortanteDireita = cortante(reacaoA, cargas, direita);
				if (cortanteEsquerda.signum() == 0) raizes.add(esquerda);
				if (cortanteEsquerda.signum() * cortanteDireita.signum() < 0) {
					for (int iteracao = 0; iteracao < 48; iteracao++) {
						BigDecimal meio = esquerda.add(direita).divide(DOIS, ESCALA, RoundingMode.HALF_UP);
						if (cortante(reacaoA, cargas, esquerda).signum()
							* cortante(reacaoA, cargas, meio).signum() <= 0) direita = meio;
						else esquerda = meio;
					}
					raizes.add(esquerda.add(direita).divide(DOIS, ESCALA, RoundingMode.HALF_UP));
				}
			}
			if (cortante(reacaoA, cargas, vao).signum() == 0) raizes.add(vao);
			BigDecimal momentoMaximo = pontos.stream().map(ponto -> momento(reacaoA, cargas, ponto))
				.max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
			for (BigDecimal raiz : raizes) momentoMaximo = momentoMaximo.max(momento(reacaoA, cargas, raiz));
			BigDecimal cortanteMaximo = pontos.stream().map(ponto -> cortante(reacaoA, cargas, ponto).abs())
				.max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
			return new Solicitacao(cargaTotal, reacaoA, reacaoB,
				momentoMaximo.setScale(12, RoundingMode.HALF_UP), cortanteMaximo);
		}

		private BigDecimal cortante(BigDecimal reacaoA, List<Carga> cargas, BigDecimal posicao) {
			BigDecimal aplicado = BigDecimal.ZERO;
			for (Carga carga : cargas) {
				BigDecimal trecho = posicao.min(carga.fim()).subtract(carga.inicio()).max(BigDecimal.ZERO);
				if (trecho.signum() == 0) continue;
				BigDecimal inclinacao = carga.qFim().subtract(carga.qInicio())
					.divide(carga.fim().subtract(carga.inicio()), ESCALA, RoundingMode.HALF_UP);
				aplicado = aplicado.add(carga.qInicio().multiply(trecho)
					.add(inclinacao.multiply(trecho.pow(2)).divide(DOIS, ESCALA, RoundingMode.HALF_UP)));
			}
			return reacaoA.subtract(aplicado);
		}

		private BigDecimal momento(BigDecimal reacaoA, List<Carga> cargas, BigDecimal posicao) {
			BigDecimal momentoCargas = BigDecimal.ZERO;
			for (Carga carga : cargas) {
				BigDecimal trecho = posicao.min(carga.fim()).subtract(carga.inicio()).max(BigDecimal.ZERO);
				if (trecho.signum() == 0) continue;
				BigDecimal inclinacao = carga.qFim().subtract(carga.qInicio())
					.divide(carga.fim().subtract(carga.inicio()), ESCALA, RoundingMode.HALF_UP);
				BigDecimal termoUniforme = posicao.subtract(carga.inicio()).multiply(carga.qInicio()).multiply(trecho)
					.subtract(carga.qInicio().multiply(trecho.pow(2)).divide(DOIS, ESCALA, RoundingMode.HALF_UP));
				BigDecimal termoVariavel = inclinacao.multiply(posicao.subtract(carga.inicio())
					.multiply(trecho.pow(2)).divide(DOIS, ESCALA, RoundingMode.HALF_UP)
					.subtract(trecho.pow(3).divide(BigDecimal.valueOf(3), ESCALA, RoundingMode.HALF_UP)));
				momentoCargas = momentoCargas.add(termoUniforme.add(termoVariavel));
			}
			return reacaoA.multiply(posicao).subtract(momentoCargas);
		}
	}
}
