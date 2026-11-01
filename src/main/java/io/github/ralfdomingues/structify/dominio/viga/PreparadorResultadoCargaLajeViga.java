package io.github.ralfdomingues.structify.dominio.viga;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Resolve as parcelas de área da laje, a carga linear e o limite resistente associado. */
final class PreparadorResultadoCargaLajeViga {
  private static final BigDecimal PESO_ESPECIFICO_CONCRETO_ARMADO = new BigDecimal("25");

  Resultado preparar(EntradaViga entrada, BigDecimal vao) {
    BigDecimal pesoCalculado =
        entrada.espessuraLaje() == null
            ? null
            : entrada.espessuraLaje().multiply(PESO_ESPECIFICO_CONCRETO_ARMADO);
    BigDecimal cargaPermanente =
        entrada.cargaLajePorArea() != null ? entrada.cargaLajePorArea() : pesoCalculado;
    if (pesoCalculado != null) cargaPermanente = cargaPermanente.max(pesoCalculado);
    BigDecimal sobrecargaUso =
        entrada.tipoUsoLaje() == null
            ? BigDecimal.ZERO
            : "PERSONALIZADO".equals(entrada.tipoUsoLaje())
                ? entrada.sobrecargaPersonalizadaLaje()
                : SobrecargasUsoLaje.obter(entrada.tipoUsoLaje());
    String aviso = null;
    if (entrada.cargaLajePorArea() != null
        && pesoCalculado != null
        && entrada.cargaLajePorArea().compareTo(pesoCalculado) < 0) {
      aviso =
          "A carga permanente conhecida é menor que o peso próprio calculado pela espessura. Revise o valor informado.";
    }
    BigDecimal fatorConversaoLinear =
        entrada.areaInfluenciaLaje().divide(vao, 8, RoundingMode.HALF_UP);
    BigDecimal pesoProprioLaje = pesoCalculado == null ? BigDecimal.ZERO : pesoCalculado;
    BigDecimal permanenteAdicionalLaje = cargaPermanente.subtract(pesoProprioLaje);
    ResultadoLimiteCarga limiteCargaLaje = null;
    if (entrada.espessuraLaje() != null) {
      BigDecimal vaoFaixaLaje =
          entrada.vaoLaje() == null
              ? entrada.areaInfluenciaLaje().divide(vao, 8, RoundingMode.HALF_UP)
              : entrada.vaoLaje();
      limiteCargaLaje =
          new CalculadoraResistenciaLajeConcreto()
              .calcular(
                  entrada.espessuraLaje(),
                  entrada.fck(),
                  vaoFaixaLaje,
                  pesoProprioLaje,
                  permanenteAdicionalLaje,
                  sobrecargaUso);
    }
    BigDecimal pesoProprioLinear = pesoProprioLaje.multiply(fatorConversaoLinear);
    BigDecimal permanenteAdicionalLinear = permanenteAdicionalLaje.multiply(fatorConversaoLinear);
    BigDecimal sobrecargaLinear = sobrecargaUso.multiply(fatorConversaoLinear);
    BigDecimal cargaLinear = pesoProprioLinear.add(permanenteAdicionalLinear).add(sobrecargaLinear);
    return new Resultado(
        pesoProprioLaje,
        permanenteAdicionalLaje,
        sobrecargaUso,
        pesoProprioLinear,
        permanenteAdicionalLinear,
        sobrecargaLinear,
        cargaLinear,
        limiteCargaLaje,
        aviso);
  }

  record Resultado(
      BigDecimal pesoProprioLaje,
      BigDecimal permanenteAdicionalLaje,
      BigDecimal sobrecargaUso,
      BigDecimal pesoProprioLinear,
      BigDecimal permanenteAdicionalLinear,
      BigDecimal sobrecargaLinear,
      BigDecimal cargaLinear,
      ResultadoLimiteCarga limiteCarga,
      String aviso) {}
}
