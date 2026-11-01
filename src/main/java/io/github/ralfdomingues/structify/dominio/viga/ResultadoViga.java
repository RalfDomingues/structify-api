package io.github.ralfdomingues.structify.dominio.viga;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoLimiteCarga;
import java.math.BigDecimal;
import java.util.List;

public record ResultadoViga(
    String codigoRegraGeometrica,
    String codigoRegraCarga,
    BigDecimal vao,
    BigDecimal largura,
    BigDecimal alturaEstimadaSemArredondamento,
    BigDecimal alturaAdotada,
    BigDecimal fck,
    List<ParcelaCargaViga> parcelasCarga,
    BigDecimal cargaCaracteristicaTotal,
    BigDecimal momentoFletorCaracteristicoMaximo,
    BigDecimal cortanteCaracteristicoMaximo,
    BigDecimal reacaoApoioA,
    BigDecimal reacaoApoioB,
    String avisoCargaLaje,
    String estadoVerificacaoEstrutural,
    String memoriaCalculo,
    String fonte,
    String limitacoes,
    CalculadoraResistenciaFlexaoConcreto.Resultado resistenciaFlexao,
    ResultadoLimiteCarga limiteCargaLaje) {}
