package io.github.ralfdomingues.structify.e2e.factory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class DadosTesteApi {
  private DadosTesteApi() {}

  public static Map<String, Object> nome(String nome) {
    return Map.of("nome", nome);
  }

  public static Map<String, Object> snapshot(double comprimento) {
    return snapshot(comprimento, null);
  }

  public static Map<String, Object> snapshot(double comprimento, UUID versaoBaseId) {
    Map<String, Object> requisicao = new HashMap<>();
    requisicao.put("versaoBaseId", versaoBaseId);
    Map<String, Object> viga = new HashMap<>();
    for (String campo :
        List.of(
            "largura",
            "fck",
            "cargaLajePorArea",
            "comprimentoLaje",
            "larguraLaje",
            "espessuraLaje",
            "tipoUsoLaje",
            "sobrecargaPersonalizadaLaje",
            "cargaAdicionalLinear",
            "naturezaCargaAdicional")) viga.put(campo, null);
    viga.put("unidadeLargura", "cm");
    viga.put("unidadeComprimentoLaje", "m");
    viga.put("unidadeLarguraLaje", "m");
    viga.put("unidadeEspessuraLaje", "cm");
    Map<String, Object> pilar = new HashMap<>();
    pilar.put("alturaLivre", null);
    pilar.put("unidadeAlturaLivre", "m");
    pilar.put("incluir", false);
    pilar.put("menorDimensao", 19);
    pilar.put("unidadeMenorDimensao", "cm");
    Map<String, Object> valores = new HashMap<>();
    valores.put("comprimento", comprimento);
    valores.put("altura", 3);
    valores.put("espessura", 9);
    valores.put("codigoMaterial", "BLOCO_CERAMICO");
    valores.put("unidadeComprimento", "m");
    valores.put("unidadeAltura", "m");
    valores.put("unidadeEspessura", "cm");
    valores.put("viga", viga);
    valores.put("pilar", pilar);
    Map<String, Object> snapshot = new HashMap<>();
    snapshot.put("schemaVersion", 1);
    snapshot.put("valores", valores);
    snapshot.put("aberturas", List.of());
    requisicao.put("snapshot", snapshot);
    return requisicao;
  }

  public static Map<String, Object> parede() {
    return Map.of(
        "comprimento",
        4,
        "altura",
        3,
        "espessura",
        0.15,
        "codigoMaterial",
        "BLOCO_CERAMICO",
        "aberturas",
        List.of());
  }
}
