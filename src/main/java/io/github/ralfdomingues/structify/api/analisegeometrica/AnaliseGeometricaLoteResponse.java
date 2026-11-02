package io.github.ralfdomingues.structify.api.analisegeometrica;

import io.github.ralfdomingues.structify.api.error.ErroCampoResponse;
import java.util.List;

public record AnaliseGeometricaLoteResponse(List<Item> resultados) {
  public record Item(
      int status,
      String mensagem,
      AnaliseGeometricaResponse resultado,
      List<ErroCampoResponse> campos) {}
}
