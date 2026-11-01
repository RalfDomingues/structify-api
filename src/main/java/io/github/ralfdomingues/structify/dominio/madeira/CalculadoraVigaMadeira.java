package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.util.List;

/**
 * Calcula ações características e resistência preliminar à flexão da seção de uma viga de madeira.
 */
public class CalculadoraVigaMadeira {
  private final CalculadorAcoesVigaMadeira calculadorAcoes = new CalculadorAcoesVigaMadeira();
  private final CalculadoraResistenciaFlexaoMadeira calculadoraResistencia =
      new CalculadoraResistenciaFlexaoMadeira();

  public Resultado calcular(Entrada entrada) {
    var acoes = calculadorAcoes.calcular(entrada);
    var resistencia =
        acoes.naturezaNaoClassificada()
            ? new CalculadoraResistenciaFlexaoMadeira.Resultado(
                "DADOS_INSUFICIENTES",
                "PERFIL_INTERNO_PROPOSTO_C14",
                null,
                null,
                null,
                null,
                null,
                false,
                null,
                null,
                "ABNT NBR 7190-1:2022, 6.3.4.",
                "A natureza de uma ou mais parcelas não separa ação permanente de variável; Md não pode ser formado.")
            : calculadoraResistencia.calcular(
                entrada.largura(),
                entrada.altura(),
                acoes.momentoPermanente(),
                acoes.momentoVariavel(),
                entrada.vao());

    return new Resultado(
        entrada.vao(),
        entrada.vaoAcoes(),
        entrada.largura(),
        entrada.altura(),
        acoes.cargaPesoProprio(),
        acoes.parcelas(),
        acoes.cargaLinearTotal(),
        acoes.cargaTotal(),
        acoes.momento(),
        acoes.reacao(),
        acoes.reacao(),
        acoes.reacao(),
        acoes.momentoPermanente(),
        acoes.momentoVariavel(),
        acoes.reacaoPermanente(),
        acoes.reacaoVariavel(),
        resistencia,
        "NAO_VERIFICADO",
        "Modelo biapoiado com carga uniformemente distribuida: Mmax = qL2/8; VA = VB = qL/2. "
            + "Para a secao, Md = 1.3 * MG,k + 1.4 * MQ,k quando as naturezas estao classificadas.",
        "Solicitações: modelo estático elementar em Melo (2013), p. 28–38. Resistência: ABNT NBR 7190-1:2022, 5.8.3–5.8.5 e 6.3.4; combinações: ABNT NBR 8681:2003, versão corrigida 2004, Tabela 5.",
        "Resistencia da secao para perfil hipotetico de projeto C14, classe de umidade 4 e longa duracao; nao caracteriza a madeira real. "
            + "Nao verifica estabilidade lateral, flecha, cisalhamento, ligacoes ou entalhes.");
  }

  public record Entrada(
      BigDecimal vao,
      BigDecimal largura,
      BigDecimal altura,
      BigDecimal pesoEspecifico,
      List<ParcelaCarga> cargasRecebidas,
      BigDecimal vaoAcoes) {
    public Entrada(
        BigDecimal vao,
        BigDecimal largura,
        BigDecimal altura,
        BigDecimal pesoEspecifico,
        List<ParcelaCarga> cargasRecebidas) {
      this(vao, largura, altura, pesoEspecifico, cargasRecebidas, vao);
    }
  }

  public record ParcelaCarga(
      String codigo,
      String descricao,
      BigDecimal valorLinear,
      String natureza,
      String memoriaCalculo) {}

  public record Resultado(
      BigDecimal vao,
      BigDecimal vaoAcoes,
      BigDecimal largura,
      BigDecimal altura,
      BigDecimal cargaLinearPesoProprio,
      List<ParcelaCarga> parcelasCarga,
      BigDecimal cargaLinearTotal,
      BigDecimal cargaTotal,
      BigDecimal momentoFletorMaximo,
      BigDecimal cortanteMaximo,
      BigDecimal reacaoApoioA,
      BigDecimal reacaoApoioB,
      BigDecimal momentoPermanenteCaracteristico,
      BigDecimal momentoVariavelCaracteristico,
      BigDecimal reacaoPermanenteCaracteristica,
      BigDecimal reacaoVariavelCaracteristica,
      CalculadoraResistenciaFlexaoMadeira.Resultado resistenciaFlexao,
      String estadoVerificacaoEstrutural,
      String memoriaCalculo,
      String fonte,
      String limitacoes) {}
}
