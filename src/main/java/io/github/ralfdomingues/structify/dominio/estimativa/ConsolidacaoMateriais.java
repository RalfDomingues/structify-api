package io.github.ralfdomingues.structify.dominio.estimativa;

import java.util.List;

public record ConsolidacaoMateriais(
    List<TotalMaterial> totais,
    List<VolumeGeometricoSemComposicao> volumesSemComposicao,
    String limitacao) {}
