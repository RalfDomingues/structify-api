package io.github.ralfdomingues.structify.service.cenario;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.util.Map;
import java.util.Set;
import org.springframework.web.server.ResponseStatusException;

/** Valida os campos serializados dos snapshots sem aplicar regras geométricas. */
final class ValidadorCamposSnapshot {
  void validarConfiguracaoParede(JsonNode parede, String prefixo) {
    validarCampos(parede.path("valores"), EsquemaCamposSnapshot.PAREDE, prefixo + "valores");
    if (!parede.path("aberturas").isArray()) throw invalido(prefixo + "aberturas");
    if (parede.path("aberturas").size() > 100) throw invalido(prefixo + "aberturas");
    for (int indice = 0; indice < parede.path("aberturas").size(); indice++)
      validarCampos(
          parede.path("aberturas").get(indice),
          EsquemaCamposSnapshot.ABERTURA,
          prefixo + "aberturas[" + indice + "]");
  }

  private void validarCampos(
      JsonNode objeto, Map<String, EsquemaCamposSnapshot.Tipo> campos, String caminho) {
    if (!objeto.isObject() || objeto.size() != campos.size()) throw invalido(caminho);
    for (var campo : campos.entrySet()) {
      JsonNode valor = objeto.get(campo.getKey());
      if (valor == null || !valido(valor, campo.getValue(), caminho + "." + campo.getKey()))
        throw invalido(caminho + "." + campo.getKey());
    }
  }

  private boolean valido(JsonNode valor, EsquemaCamposSnapshot.Tipo tipo, String caminho) {
    return switch (tipo) {
      case NUMERO -> valor.isNull() || ValidadorNumeroSnapshot.dentroDoLimite(valor);
      case UNIDADE ->
          valor.isTextual() && EsquemaCamposSnapshot.UNIDADES.contains(valor.textValue());
      case MATERIAL ->
          valor.isTextual()
              && (valor.textValue().isEmpty()
                  || Material.buscarPorCodigo(valor.textValue()).isPresent());
      case BOOLEANO -> valor.isBoolean();
      case USO ->
          valor.isNull()
              || valor.isTextual() && EsquemaCamposSnapshot.USOS.contains(valor.textValue());
      case NATUREZA ->
          valor.isNull()
              || valor.isTextual() && Set.of("PERMANENTE", "VARIAVEL").contains(valor.textValue());
      case ABERTURA -> valor.isTextual() && Set.of("PORTA", "JANELA").contains(valor.textValue());
      case VIGA -> {
        validarCampos(valor, EsquemaCamposSnapshot.VIGA, caminho);
        yield true;
      }
      case PILAR -> {
        validarCampos(valor, EsquemaCamposSnapshot.PILAR, caminho);
        yield true;
      }
    };
  }

  private ResponseStatusException invalido(String caminho) {
    return ErrosSnapshot.invalido(caminho);
  }
}
