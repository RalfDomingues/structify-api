package io.github.ralfdomingues.structify.dominio.pilar;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga;
import java.math.BigDecimal;
import java.util.List;

public record ResultadoPilar(
    String codigoRegra,
    BigDecimal alturaLivre,
    String posicao,
    BigDecimal menorDimensao,
    BigDecimal maiorDimensao,
    BigDecimal areaTeorica,
    BigDecimal areaAdotada,
    BigDecimal coeficienteCorrecaoPosicao,
    BigDecimal coeficienteAdicionalGammaN,
    BigDecimal solicitacaoVigaDeCalculo,
    BigDecimal pesoProprioPilarCaracteristico,
    BigDecimal solicitacaoTotalDeCalculo,
    List<ParcelaSolicitacaoPilar> parcelasSolicitacao,
    ResultadoLimiteCarga limiteCarga,
    String estadoVerificacaoEstrutural,
    String memoriaCalculo,
    String fonte,
    String limitacoes) {}
