package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.estimativa.ParcelaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.TotalMaterial;
import io.github.ralfdomingues.structify.dominio.madeira.CalculadoraPisoMadeira;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Monta as quantidades unitárias de assoalho e barrotes do piso superior. */
final class MontadorTotaisPisoMadeira {
  List<TotalMaterial> montar(CalculadoraPisoMadeira.Resultado piso) {
    if (piso == null) return List.of();
    BigDecimal quantidadeAssoalho =
        piso.profundidade().divide(new BigDecimal("0.30"), 0, RoundingMode.CEILING);
    return List.of(
        new TotalMaterial(
            "Tábuas de assoalho superior",
            "un",
            quantidadeAssoalho,
            List.of(
                new ParcelaMaterial(
                    "Piso superior",
                    quantidadeAssoalho,
                    "Profundidade / módulo provisório de 0,30 m, arredondado para cima; tábuas orientadas no comprimento da parede.",
                    piso.fonte(),
                    "Hipótese comercial provisória, sem reaproveitamento de cortes."))),
        new TotalMaterial(
            "Barrotes do piso superior",
            "un",
            BigDecimal.valueOf(piso.barrotes().size()),
            piso.barrotes().stream()
                .map(
                    barrote ->
                        new ParcelaMaterial(
                            "Barrote " + barrote.indice(),
                            BigDecimal.ONE,
                            "Uma peça geométrica com seção escolhida por barrote, vencendo a profundidade do piso.",
                            piso.fonte(),
                            "Peça geométrica sem emendas ou plano de corte comercial."))
                .toList()));
  }
}
