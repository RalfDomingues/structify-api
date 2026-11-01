package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;

public record SolicitacaoElementoVao(
    String codigoRegra,
    boolean aplicavel,
    BigDecimal areaTributaria,
    BigDecimal pesoPorArea,
    BigDecimal cargaCaracteristicaTotal,
    BigDecimal reacaoEsquerda,
    BigDecimal reacaoDireita,
    ResultadoLimiteCarga limiteCarga,
    String memoriaCalculo,
    String fonte,
    String hipotese,
    String limitacao) {}
