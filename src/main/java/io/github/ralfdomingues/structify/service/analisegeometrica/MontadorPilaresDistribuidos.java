package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.PainelParede;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.PilarDistribuido;
import io.github.ralfdomingues.structify.dominio.pilar.CalculadoraPilarConcreto;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.pilar.ResultadoPilar;
import io.github.ralfdomingues.structify.dominio.viga.ResultadoViga;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Distribui pilares nos limites dos painéis e agrega as reações das vigas adjacentes. */
final class MontadorPilaresDistribuidos {
  private final CalculadoraPilarConcreto calculadoraPilar = new CalculadoraPilarConcreto();

  List<PilarDistribuido> montar(
      List<PainelParede> paineis,
      List<BigDecimal> limites,
      int quantidadePaineis,
      BigDecimal comprimentoParede,
      EntradaPilar entradaPilar) {
    List<PilarDistribuido> pilares = new ArrayList<>();
    for (int indice = 0; entradaPilar != null && indice <= quantidadePaineis; indice++) {
      List<Integer> paineisConectados = new ArrayList<>();
      List<ResultadoViga> vigasConectadas = new ArrayList<>();
      if (indice > 0) {
        paineisConectados.add(indice);
        if (paineis.get(indice - 1).resultadoViga() != null)
          vigasConectadas.add(paineis.get(indice - 1).resultadoViga());
      }
      if (indice < quantidadePaineis) {
        paineisConectados.add(indice + 1);
        if (paineis.get(indice).resultadoViga() != null)
          vigasConectadas.add(paineis.get(indice).resultadoViga());
      }
      String classificacao =
          indice == 0 || indice == quantidadePaineis ? "EXTREMIDADE" : "INTERMEDIARIO";
      ResultadoPilar resultadoPilar =
          vigasConectadas.isEmpty()
              ? null
              : calculadoraPilar.calcular(
                  new EntradaPilar(
                      entradaPilar.alturaLivre(), classificacao, entradaPilar.menorDimensao()),
                  vigasConectadas);
      BigDecimal dimensaoPilar = DimensaoPilarAdotada.obter(entradaPilar);
      BigDecimal metadePilar = dimensaoPilar.divide(BigDecimal.valueOf(2));
      BigDecimal posicaoNominal = limites.get(indice);
      BigDecimal inicioPilar =
          indice == 0
              ? BigDecimal.ZERO
              : indice == quantidadePaineis
                  ? comprimentoParede.subtract(dimensaoPilar)
                  : posicaoNominal.subtract(metadePilar);
      BigDecimal fimPilar =
          indice == 0
              ? dimensaoPilar
              : indice == quantidadePaineis ? comprimentoParede : posicaoNominal.add(metadePilar);
      BigDecimal centroPilar = inicioPilar.add(fimPilar).divide(BigDecimal.valueOf(2));
      pilares.add(
          new PilarDistribuido(
              indice + 1,
              centroPilar,
              inicioPilar,
              fimPilar,
              dimensaoPilar,
              classificacao,
              List.copyOf(paineisConectados),
              resultadoPilar));
    }
    return List.copyOf(pilares);
  }
}
