package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Pre-dimensionamento geometrico controlado a partir das composicoes SINAPI AF_03/2024. */
public class CalculadoraElementosVao {
  private static final BigDecimal LIMITE_VAO = new BigDecimal("1.50");
  private static final BigDecimal LIMITE_DUAS_CONTRAVERGAS = new BigDecimal("1.20");
  private static final BigDecimal ALTURA_PECA = new BigDecimal("0.10");
  private static final BigDecimal TRASPASSE_VERGA = new BigDecimal("0.20");
  private static final BigDecimal TRASPASSE_CONTRAVERGA = new BigDecimal("0.40");
  private static final String FONTE =
      "SINAPI, Caderno Técnico de Vergas, Contravergas e Fixação de Alvenaria, AF_03/2024, páginas 13, 35, 54 a 65 e anexos 1 e 2.";
  private static final String LIMITACOES =
      "Pré-dimensionamento geométrico de peça pré-fabricada. Não dimensiona armadura, resistência, apoio local, ligação ou execução e não substitui detalhamento profissional.";

  public List<ElementoVao> calcular(Parede parede, List<Abertura> aberturas) {
    List<ElementoVao> elementos = new ArrayList<>();
    for (int indice = 0; indice < aberturas.size(); indice++) {
      Abertura abertura = aberturas.get(indice);
      if (!abertura.possuiPosicaoInformada()) continue;
      BigDecimal espessuraAdotada = aproximarEspessura(parede.espessura());
      elementos.add(
          criar(
              parede,
              abertura,
              indice + 1,
              TipoElementoVao.VERGA,
              TRASPASSE_VERGA,
              abertura.topo(),
              abertura.topo().add(ALTURA_PECA),
              espessuraAdotada));
      if (abertura.tipo() == TipoAbertura.JANELA) {
        elementos.add(
            criar(
                parede,
                abertura,
                indice + 1,
                TipoElementoVao.CONTRAVERGA,
                TRASPASSE_CONTRAVERGA,
                abertura.base().subtract(ALTURA_PECA),
                abertura.base(),
                espessuraAdotada));
      }
    }
    return List.copyOf(elementos);
  }

  private ElementoVao criar(
      Parede parede,
      Abertura abertura,
      int indice,
      TipoElementoVao tipo,
      BigDecimal traspasse,
      BigDecimal base,
      BigDecimal topo,
      BigDecimal espessuraAdotada) {
    BigDecimal inicio = abertura.inicioHorizontal().subtract(traspasse);
    BigDecimal fim = abertura.fimHorizontal().add(traspasse);
    boolean aplicavel = abertura.largura().compareTo(LIMITE_VAO) <= 0;
    boolean cabe =
        inicio.compareTo(BigDecimal.ZERO) >= 0
            && fim.compareTo(parede.comprimento()) <= 0
            && base.compareTo(BigDecimal.ZERO) >= 0
            && topo.compareTo(parede.altura()) <= 0;
    String observacao =
        tipo == TipoElementoVao.CONTRAVERGA
                && abertura.largura().compareTo(LIMITE_DUAS_CONTRAVERGAS) > 0
            ? " Duas peças pré-fabricadas posicionadas nos ângulos, conforme recomendação SINAPI para vãos acima de 1,20 m."
            : "";
    int quantidadePecas =
        tipo == TipoElementoVao.CONTRAVERGA
                && abertura.largura().compareTo(LIMITE_DUAS_CONTRAVERGAS) > 0
            ? 2
            : 1;
    String memoria =
        tipo
            + ": comprimento = "
            + abertura.largura()
            + " m + 2 × "
            + traspasse
            + " m = "
            + fim.subtract(inicio)
            + " m; espessura da parede "
            + parede.espessura()
            + " m; categoria SINAPI adotada "
            + espessuraAdotada
            + " m; seção da peça "
            + espessuraAdotada
            + " × "
            + ALTURA_PECA
            + " m."
            + observacao;
    String estado = aplicavel ? "NAO_VERIFICADO" : "NAO_SE_APLICA";
    return new ElementoVao(
        indice,
        abertura.tipo(),
        tipo,
        inicio,
        fim,
        base,
        topo,
        fim.subtract(inicio),
        ALTURA_PECA,
        espessuraAdotada,
        traspasse,
        quantidadePecas,
        aplicavel,
        cabe,
        estado,
        memoria,
        FONTE,
        LIMITACOES
            + (tipo == TipoElementoVao.CONTRAVERGA
                ? " A contraverga distribui tensões locais para reduzir fissuração sob a janela; nenhuma transferência vertical quantificada é atribuída a ela neste modelo."
                : ""),
        null);
  }

  private BigDecimal aproximarEspessura(BigDecimal espessura) {
    return List.of(new BigDecimal("0.10"), new BigDecimal("0.15"), new BigDecimal("0.20")).stream()
        .filter(categoria -> categoria.compareTo(espessura) >= 0)
        .findFirst()
        .orElse(new BigDecimal("0.20"));
  }
}
