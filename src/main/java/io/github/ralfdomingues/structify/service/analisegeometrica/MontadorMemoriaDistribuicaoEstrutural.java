package io.github.ralfdomingues.structify.service.analisegeometrica;

import java.math.BigDecimal;
import java.util.List;

/** Descreve a hipótese usada para distribuir a parede em painéis estruturais. */
final class MontadorMemoriaDistribuicaoEstrutural {
  String montar(List<BigDecimal> apoios, boolean possuiEstruturaCompleta, boolean possuiViga) {
    return !apoios.isEmpty()
        ? "Apoios intermediários explícitos nas posições "
            + apoios
            + " m definem os limites dos painéis."
            + " A existência física desses pilares e suas ligações deve ser confirmada no modelo global."
        : possuiEstruturaCompleta
            ? "Com viga e pilares configurados, a quantidade de painéis aproxima cada trecho de 4,5 m e mantém os comprimentos entre 3 m e 7 m."
                + " Os pilares foram distribuídos dentro do comprimento total da parede, nas extremidades e divisões dos painéis."
                + " A menor dimensão informada foi adotada no sentido longitudinal da parede."
            : possuiViga
                ? "Sem pilares configurados, a parede foi mantida como um único trecho preliminar no comprimento total."
                    + " Não foram criadas juntas estruturais nem apoios intermediários."
                : "Sem viga e pilares configurados, a parede foi mantida contínua, sem juntas estruturais internas."
                    + " Eventuais juntas construtivas pertencem a uma regra específica ainda não aplicada.";
  }
}
