package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria;

/** Resultado composto da análise base e, quando solicitado, da Casa de Araucária. */
public record ResultadoCasoUsoAnaliseGeometrica(
    ResultadoAnaliseGeometrica analise, ResultadoCasaAraucaria casaAraucaria) {}
