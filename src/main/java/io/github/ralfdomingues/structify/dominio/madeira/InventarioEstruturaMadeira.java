package io.github.ralfdomingues.structify.dominio.madeira;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Inventario geometrico da gaiola de madeira da Casa de Araucaria. Nao executa verificacao
 * resistente e nao reutiliza elementos de concreto.
 */
public final class InventarioEstruturaMadeira {
  private static final MontadorPecasInventarioMadeira MONTADOR_PECAS =
      new MontadorPecasInventarioMadeira();
  private static final AgregadorTotaisInventarioMadeira AGREGADOR_TOTAIS =
      new AgregadorTotaisInventarioMadeira();

  private InventarioEstruturaMadeira() {}

  public static Resultado calcular(
      BigDecimal comprimento, BigDecimal altura, int quantidadePaineis, Parametros parametros) {
    validarPositivo(comprimento, "Comprimento");
    if (quantidadePaineis < 1)
      throw new IllegalArgumentException("Quantidade de paineis deve ser positiva");
    BigDecimal vao =
        comprimento.divide(BigDecimal.valueOf(quantidadePaineis), 12, RoundingMode.HALF_UP);
    List<BigDecimal> eixos = new ArrayList<>();
    for (int indice = 0; indice <= quantidadePaineis; indice++) {
      eixos.add(
          indice == quantidadePaineis ? comprimento : vao.multiply(BigDecimal.valueOf(indice)));
    }
    return calcular(eixos, altura, parametros);
  }

  /** Usa os mesmos eixos da distribuicao exibida na cena, sem redistribuir os paineis. */
  public static Resultado calcular(
      List<BigDecimal> eixos, BigDecimal altura, Parametros parametros) {
    validarPositivo(altura, "Altura");
    if (parametros == null)
      throw new IllegalArgumentException("Parametros da estrutura sao obrigatorios");
    if (eixos == null
        || eixos.size() < 2
        || eixos.getFirst() == null
        || eixos.getFirst().compareTo(BigDecimal.ZERO) != 0) {
      throw new IllegalArgumentException("Eixos devem iniciar em zero e conter ao menos um painel");
    }
    for (int indice = 1; indice < eixos.size(); indice++) {
      if (eixos.get(indice) == null || eixos.get(indice).compareTo(eixos.get(indice - 1)) <= 0) {
        throw new IllegalArgumentException("Eixos dos paineis devem ser estritamente crescentes");
      }
    }
    if (!parametros.largurasFrechais().isEmpty()
        && parametros.largurasFrechais().size() != eixos.size() - 1) {
      throw new IllegalArgumentException("Deve haver uma largura calculada para cada frechal");
    }
    if (!parametros.largurasPilares().isEmpty()
        && parametros.largurasPilares().size() != eixos.size()) {
      throw new IllegalArgumentException("Deve haver uma largura calculada para cada pilar");
    }
    if (!parametros.alturasFrechais().isEmpty()
        && parametros.alturasFrechais().size() != eixos.size() - 1) {
      throw new IllegalArgumentException("Deve haver uma altura calculada para cada frechal");
    }
    List<Peca> pecas = MONTADOR_PECAS.montar(eixos, altura, parametros);
    var totais = AGREGADOR_TOTAIS.calcular(pecas);
    return new Resultado(
        pecas,
        totais.volume(),
        totais.peso(),
        "Geometria por eixos: um baldrame e um frechal por painel; pilares nos extremos e nas divisoes.",
        "Szucs e Batista (2007); Batista (2007), secoes 3.5.2 a 3.5.5.",
        "Inventario preliminar sem verificacao resistente, ligacoes, contraventamento, encontros ou perdas de compra.");
  }

  private static void validarPositivo(BigDecimal valor, String nome) {
    if (valor == null || valor.signum() <= 0)
      throw new IllegalArgumentException(nome + " deve ser positivo");
  }

  public enum TipoPeca {
    BALDRAME,
    FRECHAL,
    PILAR
  }

  public record Parametros(
      BigDecimal larguraViga,
      BigDecimal alturaViga,
      BigDecimal larguraPilar,
      BigDecimal profundidadePilar,
      BigDecimal pesoEspecifico,
      List<BigDecimal> largurasFrechais,
      List<BigDecimal> largurasPilares,
      List<BigDecimal> alturasFrechais) {
    public Parametros(
        BigDecimal larguraViga,
        BigDecimal alturaViga,
        BigDecimal larguraPilar,
        BigDecimal profundidadePilar,
        BigDecimal pesoEspecifico,
        List<BigDecimal> largurasFrechais,
        List<BigDecimal> largurasPilares) {
      this(
          larguraViga,
          alturaViga,
          larguraPilar,
          profundidadePilar,
          pesoEspecifico,
          largurasFrechais,
          largurasPilares,
          List.of());
    }

    public Parametros(
        BigDecimal larguraViga,
        BigDecimal alturaViga,
        BigDecimal larguraPilar,
        BigDecimal profundidadePilar,
        BigDecimal pesoEspecifico) {
      this(
          larguraViga,
          alturaViga,
          larguraPilar,
          profundidadePilar,
          pesoEspecifico,
          List.of(),
          List.of(),
          List.of());
    }

    public Parametros(
        BigDecimal larguraViga,
        BigDecimal alturaViga,
        BigDecimal larguraPilar,
        BigDecimal profundidadePilar,
        BigDecimal pesoEspecifico,
        List<BigDecimal> largurasFrechais) {
      this(
          larguraViga,
          alturaViga,
          larguraPilar,
          profundidadePilar,
          pesoEspecifico,
          largurasFrechais,
          List.of(),
          List.of());
    }

    public Parametros {
      validarPositivo(larguraViga, "Largura da viga");
      validarPositivo(alturaViga, "Altura da viga");
      validarPositivo(larguraPilar, "Largura do pilar");
      validarPositivo(profundidadePilar, "Profundidade do pilar");
      validarPositivo(pesoEspecifico, "Peso especifico");
      largurasFrechais = largurasFrechais == null ? List.of() : List.copyOf(largurasFrechais);
      largurasFrechais.forEach(largura -> validarPositivo(largura, "Largura do frechal"));
      largurasPilares = largurasPilares == null ? List.of() : List.copyOf(largurasPilares);
      largurasPilares.forEach(largura -> validarPositivo(largura, "Largura do pilar"));
      alturasFrechais = alturasFrechais == null ? List.of() : List.copyOf(alturasFrechais);
      alturasFrechais.forEach(altura -> validarPositivo(altura, "Altura do frechal"));
    }

    BigDecimal larguraFrechal(int indice) {
      return largurasFrechais.isEmpty() ? larguraViga : largurasFrechais.get(indice - 1);
    }

    BigDecimal larguraPilar(int indice) {
      return largurasPilares.isEmpty() ? larguraPilar : largurasPilares.get(indice - 1);
    }

    BigDecimal alturaFrechal(int indice) {
      return alturasFrechais.isEmpty() ? alturaViga : alturasFrechais.get(indice - 1);
    }
  }

  public record Peca(
      TipoPeca tipo,
      int indice,
      BigDecimal inicioHorizontal,
      BigDecimal fimHorizontal,
      BigDecimal comprimento,
      BigDecimal altura,
      BigDecimal larguraSecao,
      BigDecimal alturaOuProfundidadeSecao,
      BigDecimal volume,
      BigDecimal pesoProprio) {}

  public record Resultado(
      List<Peca> pecas,
      BigDecimal volumeTotal,
      BigDecimal pesoProprioTotal,
      String memoriaCalculo,
      String fonte,
      String limitacoes) {
    public List<Peca> pecasDoTipo(TipoPeca tipo) {
      return pecas.stream().filter(peca -> peca.tipo() == tipo).toList();
    }
  }
}
