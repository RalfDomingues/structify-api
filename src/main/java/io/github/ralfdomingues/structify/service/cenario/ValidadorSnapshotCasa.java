package io.github.ralfdomingues.structify.service.cenario;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.web.server.ResponseStatusException;

/** Valida a estrutura persistida das quatro paredes que formam a Casa de Araucária. */
final class ValidadorSnapshotCasa {
  private final ValidadorCamposSnapshot validadorCampos = new ValidadorCamposSnapshot();
  private final ValidadorRetanguloSnapshotCasa validadorRetangulo =
      new ValidadorRetanguloSnapshotCasa();

  void validar(JsonNode snapshot) {
    if (snapshot.size() != 3
        || !snapshot.path("paredes").isArray()
        || snapshot.path("paredes").size() != 4
        || !snapshot.path("paredeAtivaId").isTextual())
      throw invalido("Formato do snapshot incompatível");
    Set<String> ids = new HashSet<>();
    Map<String, JsonNode> paredesPorId = new HashMap<>();
    for (int indice = 0; indice < 4; indice++) {
      JsonNode parede = snapshot.path("paredes").get(indice);
      String caminho = "paredes[" + indice + "]";
      if (!parede.isObject()
          || parede.size() != 6
          || !parede.path("id").isTextual()
          || parede.path("id").textValue().isBlank()
          || parede.path("id").textValue().length() > 64
          || !ids.add(parede.path("id").textValue())) throw invalido(caminho + ".id");
      for (String coordenada : Set.of("origemX", "origemZ")) {
        JsonNode valor = parede.path(coordenada);
        if (!ValidadorNumeroSnapshot.dentroDoLimite(valor))
          throw invalido(caminho + "." + coordenada);
      }
      if (!parede.path("orientacao").isIntegralNumber()
          || java.util.stream.IntStream.of(0, 90, 180, 270)
              .noneMatch(
                  angulo ->
                      parede.path("orientacao").decimalValue().compareTo(BigDecimal.valueOf(angulo))
                          == 0)) throw invalido(caminho + ".orientacao");
      validadorCampos.validarConfiguracaoParede(parede, caminho + ".");
      paredesPorId.put(parede.path("id").textValue(), parede);
    }
    if (!ids.contains(snapshot.path("paredeAtivaId").textValue())) throw invalido("paredeAtivaId");
    validadorRetangulo.validar(paredesPorId);
  }

  private ResponseStatusException invalido(String caminho) {
    return ErrosSnapshot.invalido(caminho);
  }
}
