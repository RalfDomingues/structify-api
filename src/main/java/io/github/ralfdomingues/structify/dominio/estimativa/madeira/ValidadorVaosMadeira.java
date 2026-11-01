package io.github.ralfdomingues.structify.dominio.estimativa.madeira;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import java.util.List;

/** Valida limites da parede e sobreposição dos vãos já posicionados. */
final class ValidadorVaosMadeira {
  private ValidadorVaosMadeira() {}

  static void validar(Parede parede, List<GeometriaMadeira.Vao> vaos) {
    for (GeometriaMadeira.Vao vao : vaos) {
      if (vao.inicio().signum() < 0
          || vao.fim().compareTo(parede.comprimento()) > 0
          || vao.base().signum() < 0
          || vao.topo().compareTo(parede.altura()) > 0) {
        throw new AnaliseGeometricaInvalidaException(
            "Abertura de madeira fora dos limites da parede");
      }
    }
    for (int indice = 0; indice < vaos.size(); indice++) {
      for (int outro = indice + 1; outro < vaos.size(); outro++) {
        GeometriaMadeira.Vao a = vaos.get(indice);
        GeometriaMadeira.Vao b = vaos.get(outro);
        if (a.inicio().compareTo(b.fim()) < 0
            && a.fim().compareTo(b.inicio()) > 0
            && a.base().compareTo(b.topo()) < 0
            && a.topo().compareTo(b.base()) > 0) {
          throw new AnaliseGeometricaInvalidaException(
              "Aberturas de madeira resolvidas não podem se sobrepor; posicione cada vão explicitamente");
        }
      }
    }
  }
}
