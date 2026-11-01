package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.util.List;

/** Assoalho superior e barrotes biapoiados entre este frechal e apoio externo. */
public final class CalculadoraPisoMadeira {
  private static final BigDecimal PESO_ESPECIFICO = new BigDecimal("5.3955");
  private static final BigDecimal ESPACAMENTO_MAXIMO = new BigDecimal("0.50");
  private static final BigDecimal LARGURA_BARROTE = new BigDecimal("0.08");
  private static final BigDecimal ALTURA_BARROTE = new BigDecimal("0.20");
  private final ValidadorEntradaPisoMadeira validadorEntrada = new ValidadorEntradaPisoMadeira();
  private final CalculadoraVigaMadeira calculadoraBarrote = new CalculadoraVigaMadeira();
  private final CalculadorBarrotesPiso calculadorBarrotes = new CalculadorBarrotesPiso();

  public Resultado calcular(
      BigDecimal comprimento,
      BigDecimal profundidade,
      BigDecimal espessura,
      String tipoUso,
      BigDecimal sobrecargaPersonalizada,
      List<BigDecimal> eixosPaineis) {
    return calcular(
        comprimento,
        profundidade,
        espessura,
        tipoUso,
        sobrecargaPersonalizada,
        eixosPaineis,
        List.of());
  }

  public Resultado calcular(
      BigDecimal comprimento,
      BigDecimal profundidade,
      BigDecimal espessura,
      String tipoUso,
      BigDecimal sobrecargaPersonalizada,
      List<BigDecimal> eixosPaineis,
      List<BigDecimal> apoiosIntermediarios) {
    BigDecimal sobrecarga =
        validadorEntrada.validar(
            comprimento,
            profundidade,
            espessura,
            tipoUso,
            sobrecargaPersonalizada,
            apoiosIntermediarios);
    List<BigDecimal> apoios = apoiosIntermediarios == null ? List.of() : apoiosIntermediarios;
    BigDecimal cargaPermanentePorArea = espessura.multiply(PESO_ESPECIFICO);
    var solicitacaoAssoalho =
        calculadoraBarrote.calcular(
            new CalculadoraVigaMadeira.Entrada(
                ESPACAMENTO_MAXIMO,
                BigDecimal.ONE,
                espessura,
                PESO_ESPECIFICO,
                List.of(
                    new CalculadoraVigaMadeira.ParcelaCarga(
                        "USO",
                        "Sobrecarga de uso no assoalho",
                        sobrecarga,
                        "VARIAVEL",
                        "q = sobrecarga de uso × faixa de 1 m"))));
    var resultadoBarrotes =
        calculadorBarrotes.calcular(
            comprimento,
            profundidade,
            sobrecarga,
            cargaPermanentePorArea,
            apoios,
            eixosPaineis,
            PESO_ESPECIFICO,
            ESPACAMENTO_MAXIMO,
            LARGURA_BARROTE,
            ALTURA_BARROTE,
            calculadoraBarrote);
    List<BigDecimal> eixosApoio = resultadoBarrotes.eixosApoio();
    List<Barrote> barrotes = resultadoBarrotes.barrotes();
    AcumuladorReacoesPiso acumuladorReacoes = resultadoBarrotes.acumuladorReacoes();
    BigDecimal area = comprimento.multiply(profundidade);
    BigDecimal volumeAssoalho = area.multiply(espessura);
    BigDecimal volumeBarrotes =
        barrotes.stream().map(Barrote::volume).reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal pesoBarrotesTotal = volumeBarrotes.multiply(PESO_ESPECIFICO);
    return new Resultado(
        area,
        espessura,
        profundidade,
        volumeAssoalho,
        volumeBarrotes,
        volumeAssoalho.add(volumeBarrotes),
        pesoBarrotesTotal,
        cargaPermanentePorArea,
        sobrecarga,
        List.copyOf(barrotes),
        solicitacaoAssoalho,
        acumuladorReacoes.reacoesPaineis(),
        "NAO_VERIFICADO",
        acumuladorReacoes.reacoesPermanentesPaineis(),
        acumuladorReacoes.reacoesVariaveisPaineis(),
        "Assoalho: faixa hipotética de 1 m, espessura informada e vão de 0,50 m; qG = espessura × peso específico, "
            + "qQ = sobrecarga × 1 m e Mmax = qL²/8. Tábuas apoiadas em barrotes de 8 cm de largura e altura inicial "
            + "de 20 cm, distribuídos a até 0,50 m. A altura cresce em passos de 1 cm, até 40 cm, para atender à flexão "
            + "preliminar dos trechos calculáveis. Cada trecho biapoiado recebe "
            + "sua faixa tributária e entrega reações aos dois apoios extremos. A reação no início do primeiro trecho "
            + "é enviada ao frechal desta parede; as reações por posição nos demais apoios são reportadas separadamente.",
        "Batista (2007), seção 3.5.5 e levantamento de seções; ABNT NBR 6120:2019, Tabela 10, p. 18 e 20; IPT, ficha pinho-do-paraná.",
        "Espaçamento, seção inicial e apoios são hipóteses geométricas. A altura do barrote é selecionada individualmente "
            + "por flexão entre 20 e 40 cm; se a seção máxima não atender, a insuficiência permanece explícita. "
            + "O assoalho é representado por faixa de 1 m, biapoiada "
            + "no espaçamento máximo de 0,50 m, com perfil resistente interno C14; não caracteriza as tábuas instaladas. "
            + "Os trechos de barrote são calculados como biapoiados independentes; não verifica continuidade, flecha, ligações, "
            + "estabilidade ou soma das reações em esteios.",
        List.copyOf(eixosApoio),
        acumuladorReacoes.reacoesPorApoio(),
        acumuladorReacoes.reacoesPermanentesPorApoio(),
        acumuladorReacoes.reacoesVariaveisPorApoio());
  }

  public record Barrote(
      int indice,
      BigDecimal posicaoHorizontal,
      BigDecimal larguraTributaria,
      int indicePainel,
      BigDecimal volume,
      CalculadoraVigaMadeira.Resultado solicitacao,
      BigDecimal reacaoApoioExterno,
      List<Trecho> trechos) {}

  public record Trecho(
      BigDecimal inicio, BigDecimal fim, CalculadoraVigaMadeira.Resultado solicitacao) {}

  public record Resultado(
      BigDecimal area,
      BigDecimal espessuraAssoalho,
      BigDecimal profundidade,
      BigDecimal volumeAssoalho,
      BigDecimal volumeBarrotes,
      BigDecimal volumeTotal,
      BigDecimal pesoBarrotesTotal,
      BigDecimal pesoAssoalhoPorArea,
      BigDecimal sobrecargaUsoPorArea,
      List<Barrote> barrotes,
      CalculadoraVigaMadeira.Resultado solicitacaoAssoalho,
      List<BigDecimal> reacoesNoFrechalPorPainel,
      String estadoVerificacaoEstrutural,
      List<BigDecimal> reacoesPermanentesNoFrechalPorPainel,
      List<BigDecimal> reacoesVariaveisNoFrechalPorPainel,
      String memoriaCalculo,
      String fonte,
      String limitacoes,
      List<BigDecimal> posicoesApoios,
      List<BigDecimal> reacoesPorApoio,
      List<BigDecimal> reacoesPermanentesPorApoio,
      List<BigDecimal> reacoesVariaveisPorApoio) {}
}
