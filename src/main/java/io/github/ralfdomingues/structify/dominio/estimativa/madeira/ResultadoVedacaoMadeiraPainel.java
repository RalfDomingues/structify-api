package io.github.ralfdomingues.structify.dominio.estimativa.madeira;

import io.github.ralfdomingues.structify.dominio.estimativa.*;
import java.math.BigDecimal;

/** Quantidades instaladas e carga da vedacao no trecho geometricamente delimitado. */
public record ResultadoVedacaoMadeiraPainel(
    BigDecimal areaTabuas,
    BigDecimal metrosMataJuntas,
    int quantidadeTabuas,
    int quantidadeMataJuntas,
    BigDecimal volumeTabuas,
    BigDecimal volumeMataJuntas,
    BigDecimal volumeTotal,
    BigDecimal pesoProprio,
    BigDecimal cargaLinearMedia,
    String memoriaCalculo,
    String fonte,
    String limitacoes) {}
