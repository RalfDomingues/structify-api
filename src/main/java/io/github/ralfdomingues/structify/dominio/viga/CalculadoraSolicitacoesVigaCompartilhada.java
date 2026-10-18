package io.github.ralfdomingues.structify.dominio.viga;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import java.math.BigDecimal;
import java.util.List;

/** Calcula esforços característicos em tramos biapoiados com carga linear variável por trechos. */
public final class CalculadoraSolicitacoesVigaCompartilhada {
	private final CalculadoraTramoCompartilhado calculadoraTramo = new CalculadoraTramoCompartilhado();
	private final ValidadorTramoCompartilhado validadorTramo = new ValidadorTramoCompartilhado();

	public List<ResultadoTramo> calcular(List<EntradaTramo> entradas) {
		if (entradas == null || entradas.isEmpty())
			throw new AnaliseGeometricaInvalidaException("Informe ao menos um tramo de viga compartilhada");
		return entradas.stream().map(this::calcular).toList();
	}

	private ResultadoTramo calcular(EntradaTramo entrada) {
		validadorTramo.validar(entrada);
		List<CargaTramoCompartilhado> permanentes = entrada.trechos().stream().map(trecho ->
			new CargaTramoCompartilhado(trecho.inicio(), trecho.fim(), trecho.permanenteInicio(), trecho.permanenteFim())).toList();
		List<CargaTramoCompartilhado> variaveis = entrada.trechos().stream().map(trecho ->
			new CargaTramoCompartilhado(trecho.inicio(), trecho.fim(), trecho.variavelInicio(), trecho.variavelFim())).toList();
		List<CargaTramoCompartilhado> total = entrada.trechos().stream().map(trecho -> new CargaTramoCompartilhado(trecho.inicio(), trecho.fim(),
			trecho.permanenteInicio().add(trecho.variavelInicio()),
			trecho.permanenteFim().add(trecho.variavelFim()))).toList();
		return new ResultadoTramo(entrada.identificador(), calculadoraTramo.calcular(entrada.comprimento(), permanentes),
			calculadoraTramo.calcular(entrada.comprimento(), variaveis),
			calculadoraTramo.calcular(entrada.comprimento(), total));
	}

	public record EntradaTramo(String identificador, BigDecimal comprimento, List<TrechoCarga> trechos) { }
	public record TrechoCarga(BigDecimal inicio, BigDecimal fim, BigDecimal permanenteInicio,
		BigDecimal permanenteFim, BigDecimal variavelInicio, BigDecimal variavelFim) { }
	public record Solicitacao(BigDecimal cargaTotal, BigDecimal reacaoA, BigDecimal reacaoB,
		BigDecimal momentoMaximo, BigDecimal cortanteMaximo) { }
	public record ResultadoTramo(String identificador, Solicitacao permanente,
		Solicitacao variavel, Solicitacao total) { }

}
