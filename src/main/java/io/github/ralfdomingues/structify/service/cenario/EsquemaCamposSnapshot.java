package io.github.ralfdomingues.structify.service.cenario;

import java.util.Map;
import java.util.Set;

/** Define os campos persistidos aceitos em cada configuração de snapshot. */
final class EsquemaCamposSnapshot {
  static final Set<String> UNIDADES = Set.of("m", "cm", "mm");
  static final Set<String> USOS =
      Set.of(
          "RESIDENCIAL_GERAL",
          "SERVICO_LAVANDERIA",
          "VARANDA",
          "COBERTURA_MANUTENCAO",
          "PERSONALIZADO");
  static final Map<String, Tipo> PAREDE =
      Map.ofEntries(
          Map.entry("comprimento", Tipo.NUMERO),
          Map.entry("altura", Tipo.NUMERO),
          Map.entry("espessura", Tipo.NUMERO),
          Map.entry("codigoMaterial", Tipo.MATERIAL),
          Map.entry("unidadeComprimento", Tipo.UNIDADE),
          Map.entry("unidadeAltura", Tipo.UNIDADE),
          Map.entry("unidadeEspessura", Tipo.UNIDADE),
          Map.entry("viga", Tipo.VIGA),
          Map.entry("pilar", Tipo.PILAR));
  static final Map<String, Tipo> VIGA =
      Map.ofEntries(
          Map.entry("largura", Tipo.NUMERO), Map.entry("unidadeLargura", Tipo.UNIDADE),
          Map.entry("fck", Tipo.NUMERO), Map.entry("cargaLajePorArea", Tipo.NUMERO),
          Map.entry("comprimentoLaje", Tipo.NUMERO),
              Map.entry("unidadeComprimentoLaje", Tipo.UNIDADE),
          Map.entry("larguraLaje", Tipo.NUMERO), Map.entry("unidadeLarguraLaje", Tipo.UNIDADE),
          Map.entry("espessuraLaje", Tipo.NUMERO), Map.entry("unidadeEspessuraLaje", Tipo.UNIDADE),
          Map.entry("tipoUsoLaje", Tipo.USO), Map.entry("sobrecargaPersonalizadaLaje", Tipo.NUMERO),
          Map.entry("cargaAdicionalLinear", Tipo.NUMERO),
              Map.entry("naturezaCargaAdicional", Tipo.NATUREZA));
  static final Map<String, Tipo> PILAR =
      Map.ofEntries(
          Map.entry("alturaLivre", Tipo.NUMERO),
          Map.entry("unidadeAlturaLivre", Tipo.UNIDADE),
          Map.entry("incluir", Tipo.BOOLEANO),
          Map.entry("menorDimensao", Tipo.NUMERO),
          Map.entry("unidadeMenorDimensao", Tipo.UNIDADE));
  static final Map<String, Tipo> ABERTURA =
      Map.ofEntries(
          Map.entry("tipo", Tipo.ABERTURA), Map.entry("largura", Tipo.NUMERO),
          Map.entry("unidadeLargura", Tipo.UNIDADE), Map.entry("altura", Tipo.NUMERO),
          Map.entry("unidadeAltura", Tipo.UNIDADE), Map.entry("centroHorizontal", Tipo.NUMERO),
          Map.entry("distanciaPiso", Tipo.NUMERO), Map.entry("unidadeDistanciaPiso", Tipo.UNIDADE));

  private EsquemaCamposSnapshot() {}

  enum Tipo {
    NUMERO,
    UNIDADE,
    MATERIAL,
    BOOLEANO,
    USO,
    NATUREZA,
    ABERTURA,
    VIGA,
    PILAR
  }
}
