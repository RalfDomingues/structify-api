package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.estimativa.ConsolidacaoMateriais;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;

/** Resultados materiais reconciliados para a Casa de Araucária. */
public record ResultadoMateriaisCasaAraucaria(
    EstimativaMaterial estimativa, ConsolidacaoMateriais consolidacao) {}
