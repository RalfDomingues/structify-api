package io.github.ralfdomingues.structify.service.cenario;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import org.springframework.web.server.ResponseStatusException;

/** Valida a geometria e os campos persistidos para snapshots com paredes adicionais livres. */
final class ValidadorSnapshotParedesLivres {
  private static final BigDecimal TOLERANCIA_GEOMETRIA = new BigDecimal("0.000001");
  private final ValidadorCamposSnapshot validadorCampos = new ValidadorCamposSnapshot();

  void validar(JsonNode snapshot) {
    if (snapshot.size() != 4
        || !snapshot.path("aberturas").isArray()
        || !snapshot.path("paredesAdicionais").isArray()
        || snapshot.path("paredesAdicionais").isEmpty()
        || snapshot.path("paredesAdicionais").size() > 100) throw invalido("paredesAdicionais");
    validarConfiguracaoParede(snapshot, "");
    Set<Long> ids = new HashSet<>();
    for (int indice = 0; indice < snapshot.path("paredesAdicionais").size(); indice++) {
      JsonNode parede = snapshot.path("paredesAdicionais").get(indice);
      String caminho = "paredesAdicionais[" + indice + "]";
      if (!parede.isObject()
          || (parede.size() != 10 && parede.size() != 12)
          || !parede.path("id").isIntegralNumber()
          || parede.path("id").longValue() <= 0
          || !ids.add(parede.path("id").longValue())
          || !Set.of("X", "Z").contains(parede.path("eixo").asText())
          || !parede.path("sentido").isIntegralNumber()
          || Math.abs(parede.path("sentido").longValue()) != 1) throw invalido(caminho);
      if (parede.size() == 12) validarConfiguracaoParede(parede, caminho + ".");
      for (String coordenada :
          Set.of("inicioX", "inicioZ", "fimX", "fimZ", "baseY", "altura", "espessura")) {
        JsonNode valor = parede.path(coordenada);
        if (!ValidadorNumeroSnapshot.dentroDoLimite(valor))
          throw invalido(caminho + "." + coordenada);
      }
      boolean eixoX = parede.path("eixo").asText().equals("X");
      BigDecimal comprimento =
          eixoX
              ? parede
                  .path("fimZ")
                  .decimalValue()
                  .subtract(parede.path("inicioZ").decimalValue())
                  .abs()
              : parede
                  .path("fimX")
                  .decimalValue()
                  .subtract(parede.path("inicioX").decimalValue())
                  .abs();
      BigDecimal desvio =
          eixoX
              ? parede
                  .path("fimX")
                  .decimalValue()
                  .subtract(parede.path("inicioX").decimalValue())
                  .abs()
              : parede
                  .path("fimZ")
                  .decimalValue()
                  .subtract(parede.path("inicioZ").decimalValue())
                  .abs();
      if (comprimento.compareTo(BigDecimal.valueOf(0.5)) < 0
          || desvio.compareTo(TOLERANCIA_GEOMETRIA) > 0
          || parede.path("altura").decimalValue().signum() <= 0
          || parede.path("espessura").decimalValue().compareTo(BigDecimal.valueOf(0.05)) < 0)
        throw invalido(caminho + ": geometria");
    }
  }

  private void validarConfiguracaoParede(JsonNode parede, String prefixo) {
    validadorCampos.validarConfiguracaoParede(parede, prefixo);
  }

  private ResponseStatusException invalido(String caminho) {
    return ErrosSnapshot.invalido(caminho);
  }
}
