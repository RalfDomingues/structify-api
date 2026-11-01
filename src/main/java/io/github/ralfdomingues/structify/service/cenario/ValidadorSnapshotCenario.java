package io.github.ralfdomingues.structify.service.cenario;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ValidadorSnapshotCenario {
  private final ValidadorCamposSnapshot validadorCampos = new ValidadorCamposSnapshot();
  private final ValidadorSnapshotParedesLivres validadorParedesLivres =
      new ValidadorSnapshotParedesLivres();
  private final ValidadorSnapshotCasa validadorCasa = new ValidadorSnapshotCasa();

  public void validar(JsonNode snapshot) {
    if (snapshot == null
        || !snapshot.isObject()
        || !snapshot.path("schemaVersion").isIntegralNumber())
      throw invalido("Formato do snapshot incompatível");
    if (snapshot.path("schemaVersion").decimalValue().compareTo(BigDecimal.ONE) == 0) {
      validarParedeUnica(snapshot);
    } else if (snapshot.path("schemaVersion").decimalValue().compareTo(BigDecimal.valueOf(2))
        == 0) {
      validadorCasa.validar(snapshot);
    } else if (snapshot.path("schemaVersion").decimalValue().compareTo(BigDecimal.valueOf(3))
        == 0) {
      validadorParedesLivres.validar(snapshot);
    } else {
      throw invalido("Formato do snapshot incompatível");
    }
  }

  private void validarParedeUnica(JsonNode snapshot) {
    if (snapshot.size() != 3 || !snapshot.path("aberturas").isArray())
      throw invalido("Formato do snapshot incompatível");
    validarConfiguracaoParede(snapshot, "");
  }

  private void validarConfiguracaoParede(JsonNode parede, String prefixo) {
    validadorCampos.validarConfiguracaoParede(parede, prefixo);
  }

  private ResponseStatusException invalido(String caminho) {
    return ErrosSnapshot.invalido(caminho);
  }
}
