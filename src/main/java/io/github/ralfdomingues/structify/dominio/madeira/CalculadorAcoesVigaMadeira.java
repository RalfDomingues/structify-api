package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Consolida as parcelas características e deriva reações e momentos da viga. */
final class CalculadorAcoesVigaMadeira {
  private static final int ESCALA = 10;

  Resultado calcular(CalculadoraVigaMadeira.Entrada entrada) {
    if (entrada == null)
      throw new IllegalArgumentException("Entrada da viga de madeira e obrigatoria");
    validarPositivo(entrada.vao(), "Vao");
    validarPositivo(entrada.largura(), "Largura");
    validarPositivo(entrada.altura(), "Altura");
    validarPositivo(entrada.pesoEspecifico(), "Peso especifico");
    validarPositivo(entrada.vaoAcoes(), "Vao das acoes");
    if (entrada.cargasRecebidas() == null)
      throw new IllegalArgumentException("Cargas recebidas sao obrigatorias");

    BigDecimal cargaPesoProprio =
        entrada.largura().multiply(entrada.altura()).multiply(entrada.pesoEspecifico());
    BigDecimal cargaPermanente = BigDecimal.ZERO;
    BigDecimal cargaVariavel = BigDecimal.ZERO;
    boolean naturezaNaoClassificada = false;
    List<CalculadoraVigaMadeira.ParcelaCarga> parcelas = new ArrayList<>(entrada.cargasRecebidas());
    for (CalculadoraVigaMadeira.ParcelaCarga parcela : parcelas) {
      if (parcela == null || parcela.valorLinear() == null || parcela.valorLinear().signum() < 0) {
        throw new IllegalArgumentException("Cargas recebidas devem ser nao negativas");
      }
    }
    parcelas.add(
        new CalculadoraVigaMadeira.ParcelaCarga(
            "PESO_PROPRIO",
            "Peso proprio da viga de madeira",
            cargaPesoProprio,
            "PERMANENTE",
            "q = largura x altura x peso especifico"));
    for (CalculadoraVigaMadeira.ParcelaCarga parcela : parcelas) {
      if ("PERMANENTE".equals(parcela.natureza()))
        cargaPermanente = cargaPermanente.add(parcela.valorLinear());
      else if ("VARIAVEL".equals(parcela.natureza()))
        cargaVariavel = cargaVariavel.add(parcela.valorLinear());
      else naturezaNaoClassificada = true;
    }

    BigDecimal cargaLinearTotal =
        parcelas.stream()
            .map(CalculadoraVigaMadeira.ParcelaCarga::valorLinear)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal cargaTotal = cargaLinearTotal.multiply(entrada.vaoAcoes());
    BigDecimal reacao = cargaTotal.divide(BigDecimal.valueOf(2), ESCALA, RoundingMode.HALF_UP);
    BigDecimal reacaoPermanente =
        cargaPermanente
            .multiply(entrada.vaoAcoes())
            .divide(BigDecimal.valueOf(2), ESCALA, RoundingMode.HALF_UP);
    BigDecimal reacaoVariavel =
        cargaVariavel
            .multiply(entrada.vaoAcoes())
            .divide(BigDecimal.valueOf(2), ESCALA, RoundingMode.HALF_UP);
    BigDecimal fatorMomento =
        entrada.vao().pow(2).divide(BigDecimal.valueOf(8), ESCALA, RoundingMode.HALF_UP);
    BigDecimal momento = cargaLinearTotal.multiply(fatorMomento);
    BigDecimal momentoPermanente = cargaPermanente.multiply(fatorMomento);
    BigDecimal momentoVariavel = cargaVariavel.multiply(fatorMomento);
    return new Resultado(
        cargaPesoProprio,
        List.copyOf(parcelas),
        cargaLinearTotal,
        cargaTotal,
        reacao,
        momento,
        momentoPermanente,
        momentoVariavel,
        reacaoPermanente,
        reacaoVariavel,
        naturezaNaoClassificada);
  }

  private static void validarPositivo(BigDecimal valor, String nome) {
    if (valor == null || valor.signum() <= 0)
      throw new IllegalArgumentException(nome + " deve ser positivo");
  }

  record Resultado(
      BigDecimal cargaPesoProprio,
      List<CalculadoraVigaMadeira.ParcelaCarga> parcelas,
      BigDecimal cargaLinearTotal,
      BigDecimal cargaTotal,
      BigDecimal reacao,
      BigDecimal momento,
      BigDecimal momentoPermanente,
      BigDecimal momentoVariavel,
      BigDecimal reacaoPermanente,
      BigDecimal reacaoVariavel,
      boolean naturezaNaoClassificada) {}
}
