package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Separa os momentos característicos por natureza da ação para a verificação resistente. */
final class CalculadorMomentosVigaBiapoiada {
  Momentos calcular(List<ParcelaCargaViga> parcelas, BigDecimal pesoProprio, BigDecimal vao) {
    BigDecimal permanenteEstrutural =
        pesoProprio
            .multiply(vao.pow(2))
            .divide(new BigDecimal("8"), 8, RoundingMode.HALF_UP)
            .add(
                parcelas.stream()
                    .filter(p -> p.codigo().equals("LAJE_PESO_PROPRIO"))
                    .map(
                        p ->
                            p.valor()
                                .multiply(vao.pow(2))
                                .divide(new BigDecimal("8"), 8, RoundingMode.HALF_UP))
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
    BigDecimal permanenteOutros =
        parcelas.stream()
            .filter(
                p ->
                    p.natureza().equals("PERMANENTE")
                        && !p.codigo().equals("PESO_PROPRIO_VIGA")
                        && !p.codigo().equals("LAJE_PESO_PROPRIO"))
            .map(
                p ->
                    p.valor()
                        .multiply(vao.pow(2))
                        .divide(new BigDecimal("8"), 8, RoundingMode.HALF_UP))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal variavel =
        parcelas.stream()
            .filter(p -> p.natureza().equals("VARIAVEL"))
            .map(
                p ->
                    p.valor()
                        .multiply(vao.pow(2))
                        .divide(new BigDecimal("8"), 8, RoundingMode.HALF_UP))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    return new Momentos(permanenteEstrutural, permanenteOutros, variavel);
  }

  record Momentos(
      BigDecimal permanenteEstrutural, BigDecimal permanenteOutros, BigDecimal variavel) {}
}
