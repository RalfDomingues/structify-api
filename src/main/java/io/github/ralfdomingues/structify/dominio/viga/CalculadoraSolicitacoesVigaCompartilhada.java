package io.github.ralfdomingues.structify.dominio.viga;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import java.math.BigDecimal;
import java.util.List;

/** Calcula esforços característicos em tramos biapoiados com carga linear variável por trechos. */
public final class CalculadoraSolicitacoesVigaCompartilhada {
  private final CalculadoraTramoCompartilhado calculadoraTramo =
      new CalculadoraTramoCompartilhado();
  private final ValidadorTramoCompartilhado validadorTramo = new ValidadorTramoCompartilhado();
  private final CalculadoraResistenciaFlexaoConcreto calculadoraResistencia =
      new CalculadoraResistenciaFlexaoConcreto();

  public List<ResultadoTramo> calcular(List<EntradaTramo> entradas) {
    if (entradas == null || entradas.isEmpty())
      throw new AnaliseGeometricaInvalidaException(
          "Informe ao menos um tramo de viga compartilhada");
    return entradas.stream().map(this::calcular).toList();
  }

  private ResultadoTramo calcular(EntradaTramo entrada) {
    validadorTramo.validar(entrada);
    validarSecao(entrada);
    List<CargaTramoCompartilhado> permanentes =
        entrada.trechos().stream()
            .map(
                trecho ->
                    new CargaTramoCompartilhado(
                        trecho.inicio(),
                        trecho.fim(),
                        trecho.permanenteInicio(),
                        trecho.permanenteFim()))
            .toList();
    List<CargaTramoCompartilhado> variaveis =
        entrada.trechos().stream()
            .map(
                trecho ->
                    new CargaTramoCompartilhado(
                        trecho.inicio(),
                        trecho.fim(),
                        trecho.variavelInicio(),
                        trecho.variavelFim()))
            .toList();
    List<CargaTramoCompartilhado> total =
        entrada.trechos().stream()
            .map(
                trecho ->
                    new CargaTramoCompartilhado(
                        trecho.inicio(),
                        trecho.fim(),
                        trecho.permanenteInicio().add(trecho.variavelInicio()),
                        trecho.permanenteFim().add(trecho.variavelFim())))
            .toList();
    Solicitacao permanente = calculadoraTramo.calcular(entrada.comprimento(), permanentes);
    Solicitacao variavel = calculadoraTramo.calcular(entrada.comprimento(), variaveis);
    Solicitacao solicitacaoTotal = calculadoraTramo.calcular(entrada.comprimento(), total);
    BigDecimal pesoProprioLinear =
        entrada.largura().multiply(entrada.altura()).multiply(new BigDecimal("25"));
    List<CargaTramoCompartilhado> perfilDeCalculo =
        entrada.trechos().stream()
            .map(
                trecho ->
                    new CargaTramoCompartilhado(
                        trecho.inicio(),
                        trecho.fim(),
                        cargaDeCalculo(
                            trecho.permanenteInicio(), trecho.variavelInicio(), pesoProprioLinear),
                        cargaDeCalculo(
                            trecho.permanenteFim(), trecho.variavelFim(), pesoProprioLinear)))
            .toList();
    BigDecimal momentoDeCalculo =
        calculadoraTramo.calcular(entrada.comprimento(), perfilDeCalculo).momentoMaximo();
    var resistencia =
        calculadoraResistencia.calcularParaMomentoDeCalculo(
            entrada.largura(),
            entrada.altura(),
            entrada.fck(),
            momentoDeCalculo,
            entrada.comprimento());
    return new ResultadoTramo(
        entrada.identificador(), permanente, variavel, solicitacaoTotal, resistencia);
  }

  private BigDecimal cargaDeCalculo(
      BigDecimal permanente, BigDecimal variavel, BigDecimal pesoProprio) {
    return pesoProprio
        .multiply(new BigDecimal("1.35"))
        .add(permanente.subtract(pesoProprio).max(BigDecimal.ZERO).multiply(new BigDecimal("1.50")))
        .add(variavel.multiply(new BigDecimal("1.50")));
  }

  private void validarSecao(EntradaTramo entrada) {
    if (entrada.largura() == null
        || entrada.largura().signum() <= 0
        || entrada.altura() == null
        || entrada.altura().signum() <= 0
        || entrada.fck() == null
        || entrada.fck().signum() <= 0)
      throw new AnaliseGeometricaInvalidaException(
          "Informe seção e classe do concreto positivos para cada tramo");
  }

  public record EntradaTramo(
      String identificador,
      BigDecimal comprimento,
      BigDecimal largura,
      BigDecimal altura,
      BigDecimal fck,
      List<TrechoCarga> trechos) {}

  public record TrechoCarga(
      BigDecimal inicio,
      BigDecimal fim,
      BigDecimal permanenteInicio,
      BigDecimal permanenteFim,
      BigDecimal variavelInicio,
      BigDecimal variavelFim) {}

  public record Solicitacao(
      BigDecimal cargaTotal,
      BigDecimal reacaoA,
      BigDecimal reacaoB,
      BigDecimal momentoMaximo,
      BigDecimal cortanteMaximo) {}

  public record ResultadoTramo(
      String identificador,
      Solicitacao permanente,
      Solicitacao variavel,
      Solicitacao total,
      CalculadoraResistenciaFlexaoConcreto.Resultado resistenciaFlexao) {}
}
