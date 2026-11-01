package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.CalculadoraSolicitacoesVao;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.regratecnica.RegraCargaLinearParede;
import io.github.ralfdomingues.structify.dominio.regratecnica.RegraResistenciaParede;
import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import java.util.List;

/** Aplica as regras da parede e calcula as solicitações dos elementos locais dos vãos. */
final class AvaliadorRegrasParede {
  private final RegraCargaLinearParede regraCargaLinearParede = new RegraCargaLinearParede();
  private final RegraResistenciaParede regraResistenciaParede = new RegraResistenciaParede();
  private final CalculadoraSolicitacoesVao calculadoraSolicitacoesVao =
      new CalculadoraSolicitacoesVao();

  Resultado avaliar(
      Parede parede,
      Material material,
      List<Abertura> aberturas,
      List<ElementoVao> elementosVao,
      EntradaViga entradaViga) {
    ResultadoRegraTecnica cargaParede = regraCargaLinearParede.avaliar(parede, material, aberturas);
    List<ResultadoRegraTecnica> regras =
        List.of(cargaParede, regraResistenciaParede.avaliar(parede, material, cargaParede.valor()));
    List<ElementoVao> elementosComSolicitacoes =
        calculadoraSolicitacoesVao.calcular(
            parede,
            aberturas,
            elementosVao,
            regras.getFirst(),
            regraCargaLinearParede.pesoPorAreaNominal(parede, material),
            entradaViga == null ? null : entradaViga.espessuraLaje());
    return new Resultado(regras, elementosComSolicitacoes);
  }

  record Resultado(List<ResultadoRegraTecnica> regras, List<ElementoVao> elementosVao) {}
}
