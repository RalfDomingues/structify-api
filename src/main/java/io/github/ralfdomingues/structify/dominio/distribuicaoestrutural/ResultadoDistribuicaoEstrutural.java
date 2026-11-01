package io.github.ralfdomingues.structify.dominio.distribuicaoestrutural;

import java.math.BigDecimal;
import java.util.List;

public record ResultadoDistribuicaoEstrutural(
    String codigoRegra,
    int quantidadePaineis,
    int quantidadePilares,
    BigDecimal comprimentoAlvo,
    BigDecimal comprimentoMinimoReferencia,
    BigDecimal comprimentoMaximoReferencia,
    List<PainelParede> paineis,
    List<PilarDistribuido> pilares,
    String estadoVerificacaoEstrutural,
    String memoriaCalculo,
    String fonte,
    String limitacoes) {}
