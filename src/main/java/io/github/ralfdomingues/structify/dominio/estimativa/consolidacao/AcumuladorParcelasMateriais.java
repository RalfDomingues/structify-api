package io.github.ralfdomingues.structify.dominio.estimativa.consolidacao;

import io.github.ralfdomingues.structify.dominio.estimativa.ConsolidacaoMateriais;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaComponente;
import io.github.ralfdomingues.structify.dominio.estimativa.ParcelaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.TotalMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.VolumeGeometricoSemComposicao;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Agrupa parcelas por material e unidade, preservando ordem e origem dos consumos. */
final class AcumuladorParcelasMateriais {
  private static final String RESUMO =
      "Totais por material e unidade, sem somar grandezas diferentes. Concreto C25 considera somente concretagem com insumo usinado bombeável e perdas do SINAPI; armadura e formas dependem de detalhamento e não entram no total. Outros fck permanecem como volume geométrico até composição específica.";
  private final Map<String, List<ParcelaMaterial>> parcelasPorMaterial = new LinkedHashMap<>();
  private final Map<String, String> unidades = new LinkedHashMap<>();

  void adicionarComponente(EstimativaComponente componente, String memoriaEstimativa) {
    adicionar(
        componente.componente(),
        componente.unidade(),
        new ParcelaMaterial(
            "Parede",
            componente.quantidade(),
            componente.memoriaCalculo() + detalhePerdas(componente),
            memoriaEstimativa,
            componente.incidenciaPerda()));
  }

  void adicionar(String material, String unidade, ParcelaMaterial parcela) {
    unidades.put(material, unidade);
    parcelasPorMaterial.computeIfAbsent(material, ignorado -> new ArrayList<>()).add(parcela);
  }

  ConsolidacaoMateriais consolidar(
      List<VolumeGeometricoSemComposicao> volumes, boolean composicaoC25) {
    List<TotalMaterial> totais = new ArrayList<>();
    parcelasPorMaterial.forEach(
        (material, parcelas) ->
            totais.add(
                new TotalMaterial(
                    material,
                    unidades.get(material),
                    parcelas.stream()
                        .map(ParcelaMaterial::quantidade)
                        .reduce(BigDecimal.ZERO, BigDecimal::add),
                    List.copyOf(parcelas))));
    return new ConsolidacaoMateriais(
        List.copyOf(totais), composicaoC25 ? List.of() : volumes, RESUMO);
  }

  private String detalhePerdas(EstimativaComponente componente) {
    StringBuilder detalhe = new StringBuilder();
    if (componente.metodoPerda() != null)
      detalhe.append(" Método de perda: ").append(componente.metodoPerda()).append(".");
    if (componente.percentualPerda() != null)
      detalhe.append(" Percentual: ").append(componente.percentualPerda()).append("%.");
    if (componente.fontePerda() != null)
      detalhe.append(" Fonte da perda: ").append(componente.fontePerda()).append(".");
    return detalhe.toString();
  }
}
