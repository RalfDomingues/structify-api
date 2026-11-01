package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaComponente;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.NomesComponentesMadeira;
import java.math.BigDecimal;
import java.util.List;

/** Substitui quantidades genéricas pelas quantidades inteiras calculadas por painel. */
final class ReconciliadorComponentesVedacao {
  List<EstimativaComponente> reconciliar(
      List<EstimativaComponente> componentes, BigDecimal totalTabuas, BigDecimal totalMataJuntas) {
    return componentes.stream()
        .map(componente -> reconciliar(componente, totalTabuas, totalMataJuntas))
        .toList();
  }

  private EstimativaComponente reconciliar(
      EstimativaComponente componente, BigDecimal totalTabuas, BigDecimal totalMataJuntas) {
    boolean tabuas = componente.componente().equals(NomesComponentesMadeira.TABUAS_FECHAMENTO);
    BigDecimal quantidade =
        tabuas
            ? totalTabuas
            : componente.componente().equals(NomesComponentesMadeira.MATA_JUNTAS_DUAS_FACES)
                ? totalMataJuntas
                : componente.quantidade();
    String memoria =
        tabuas
            ? "Soma das tábuas inteiras calculadas por painel, sem reaproveitamento de cortes: "
                + totalTabuas.toPlainString()
                + " un. "
                + componente.memoriaCalculo()
            : componente.memoriaCalculo();
    return new EstimativaComponente(
        componente.componente(),
        quantidade,
        componente.unidade(),
        memoria,
        componente.metodoPerda(),
        componente.percentualPerda(),
        componente.fontePerda(),
        componente.incidenciaPerda());
  }
}
