package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;

public record ElementoVao(
    int indiceAbertura,
    TipoAbertura tipoAbertura,
    TipoElementoVao tipoElemento,
    BigDecimal inicioHorizontal,
    BigDecimal fimHorizontal,
    BigDecimal base,
    BigDecimal topo,
    BigDecimal comprimento,
    BigDecimal altura,
    BigDecimal espessuraAdotada,
    BigDecimal traspasse,
    int quantidadePecas,
    boolean aplicavel,
    boolean cabeNaParede,
    String estadoVerificacaoEstrutural,
    String memoriaCalculo,
    String fonte,
    String limitacoes,
    SolicitacaoElementoVao solicitacao) {}
