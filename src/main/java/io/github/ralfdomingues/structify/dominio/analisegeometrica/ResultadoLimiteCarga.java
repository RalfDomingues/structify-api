package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;

/** Par simples para exibir carga de cálculo e limite do perfil de referência na mesma unidade. */
public record ResultadoLimiteCarga(
    String estado,
    BigDecimal cargaSolicitanteKN,
    BigDecimal limiteResistenteKN,
    boolean capacidadeSuficiente,
    String perfil,
    String fonte,
    String limitacoes) {}
