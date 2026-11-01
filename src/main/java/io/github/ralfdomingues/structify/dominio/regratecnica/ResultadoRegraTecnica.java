package io.github.ralfdomingues.structify.dominio.regratecnica;

import java.math.BigDecimal;

public record ResultadoRegraTecnica(
    String codigoRegra,
    String nome,
    NivelResultadoRegra nivel,
    boolean aplicavel,
    String mensagem,
    BigDecimal valor,
    String unidade,
    String memoriaCalculo,
    String fonte,
    String limitacoes,
    String versao,
    String interpretacao,
    String motivoAplicabilidade,
    String referenciaAtualRelacionada,
    String confiabilidadeRegra,
    String estadoVerificacaoEstrutural,
    String grandeza,
    String elementoAnalisado,
    String trechoAtuacao,
    String naturezaResultado) {
  public ResultadoRegraTecnica(
      String codigoRegra,
      String nome,
      NivelResultadoRegra nivel,
      boolean aplicavel,
      String mensagem,
      BigDecimal valor,
      String unidade,
      String memoriaCalculo,
      String fonte,
      String limitacoes,
      String versao,
      String interpretacao,
      String motivoAplicabilidade,
      String referenciaAtualRelacionada) {
    this(
        codigoRegra,
        nome,
        nivel,
        aplicavel,
        mensagem,
        valor,
        unidade,
        memoriaCalculo,
        fonte,
        limitacoes,
        versao,
        interpretacao,
        motivoAplicabilidade,
        referenciaAtualRelacionada,
        "NÃO INFORMADA",
        "NÃO VERIFICADO",
        "Não informada",
        "Não informado",
        "Não informado",
        "INFORMAÇÃO");
  }
}
