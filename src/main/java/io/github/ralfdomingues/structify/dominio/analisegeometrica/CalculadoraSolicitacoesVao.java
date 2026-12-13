package io.github.ralfdomingues.structify.dominio.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Decompõe uma parcela da ação nominal da parede; não acrescenta carga à viga global. */
public class CalculadoraSolicitacoesVao {
  private final CalculadorSolicitacaoContraverga calculadorContraverga =
      new CalculadorSolicitacaoContraverga();
  private final CalculadorSolicitacaoVerga calculadorVerga = new CalculadorSolicitacaoVerga();

  public List<ElementoVao> calcular(
      Parede parede,
      List<Abertura> aberturas,
      List<ElementoVao> elementos,
      ResultadoRegraTecnica cargaParede,
      BigDecimal pesoPorAreaNominal,
      BigDecimal espessuraLaje) {
    List<ElementoVao> calculados = new ArrayList<>();
    BigDecimal topoAlvenaria =
        parede.altura().subtract(espessuraLaje == null ? BigDecimal.ZERO : espessuraLaje);
    for (ElementoVao elemento : elementos) {
      SolicitacaoElementoVao solicitacao = null;
      if (elemento.tipoElemento() == TipoElementoVao.CONTRAVERGA) {
        Abertura abertura = aberturas.get(elemento.indiceAbertura() - 1);
        solicitacao = calculadorContraverga.calcular(elemento, abertura);
      } else if (elemento.tipoElemento() == TipoElementoVao.VERGA) {
        Abertura abertura = aberturas.get(elemento.indiceAbertura() - 1);
        solicitacao =
            calculadorVerga.calcular(
                elemento, abertura, aberturas, topoAlvenaria, cargaParede, pesoPorAreaNominal);
      }
      calculados.add(
          new ElementoVao(
              elemento.indiceAbertura(),
              elemento.tipoAbertura(),
              elemento.tipoElemento(),
              elemento.inicioHorizontal(),
              elemento.fimHorizontal(),
              elemento.base(),
              elemento.topo(),
              elemento.comprimento(),
              elemento.altura(),
              elemento.espessuraAdotada(),
              elemento.traspasse(),
              elemento.quantidadePecas(),
              elemento.aplicavel(),
              elemento.cabeNaParede(),
              elemento.estadoVerificacaoEstrutural(),
              elemento.memoriaCalculo(),
              elemento.fonte(),
              elemento.limitacoes(),
              solicitacao));
    }
    return List.copyOf(calculados);
  }
}
