package io.github.ralfdomingues.structify.dominio.estimativa.madeira;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.estimativa.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Geometria comum aos quantitativos e ao peso próprio da composição de madeira. */
public final class GeometriaMadeira {
  private GeometriaMadeira() {}

  /** Comprimento instalado conforme a modulacao informada para a variante. */
  public static BigDecimal metrosMataJuntas(
      Parede parede, List<Abertura> aberturas, BigDecimal moduloTabua) {
    return trechosMataJuntas(parede, aberturas, moduloTabua).stream()
        .map(trecho -> trecho.topo().subtract(trecho.base()))
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  /** Retorna apenas madeira instalada; cada trecho tem posicao e face para a cena. */
  public static List<TrechoMataJunta> trechosMataJuntas(
      Parede parede, List<Abertura> aberturas, BigDecimal moduloTabua) {
    if (moduloTabua == null || moduloTabua.signum() <= 0) {
      throw new IllegalArgumentException("O modulo da tabua deve ser positivo");
    }
    List<Vao> vaos = posicionarAberturas(aberturas);
    List<TrechoMataJunta> trechos = new ArrayList<>();
    for (BigDecimal x = moduloTabua;
        x.compareTo(parede.comprimento()) < 0;
        x = x.add(moduloTabua)) {
      BigDecimal posicao = x;
      BigDecimal cursor = BigDecimal.ZERO;
      List<Vao> interceptados =
          vaos.stream()
              .filter(
                  vao -> posicao.compareTo(vao.inicio()) > 0 && posicao.compareTo(vao.fim()) < 0)
              .sorted(Comparator.comparing(Vao::base))
              .toList();
      for (Vao vao : interceptados) {
        BigDecimal inicioAberto = vao.base().max(cursor);
        if (inicioAberto.compareTo(cursor) > 0)
          adicionarNasDuasFaces(trechos, x, cursor, inicioAberto);
        cursor = cursor.max(vao.topo());
      }
      if (cursor.compareTo(parede.altura()) < 0)
        adicionarNasDuasFaces(trechos, x, cursor, parede.altura());
    }
    return List.copyOf(trechos);
  }

  private static void adicionarNasDuasFaces(
      List<TrechoMataJunta> trechos, BigDecimal x, BigDecimal base, BigDecimal topo) {
    trechos.add(new TrechoMataJunta(x, base, topo, "INTERNA"));
    trechos.add(new TrechoMataJunta(x, base, topo, "EXTERNA"));
  }

  public static List<Vao> posicionarAberturas(List<Abertura> aberturas) {
    return PosicionadorAberturasMadeira.posicionar(aberturas);
  }

  public static void validarVaosResolvidos(Parede parede, List<Abertura> aberturas) {
    ValidadorVaosMadeira.validar(parede, posicionarAberturas(aberturas));
  }

  public record Vao(BigDecimal inicio, BigDecimal fim, BigDecimal base, BigDecimal topo) {}

  public record TrechoMataJunta(BigDecimal x, BigDecimal base, BigDecimal topo, String face) {}
}
