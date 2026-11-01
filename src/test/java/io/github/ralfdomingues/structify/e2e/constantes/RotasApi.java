package io.github.ralfdomingues.structify.e2e.constantes;

import java.util.UUID;

public final class RotasApi {
  public static final String ORIGEM_FRONTEND = "http://localhost:4200";
  public static final String PERFIS = "/api/perfis-locais";
  public static final String ANALISES = "/api/analises-geometricas";
  public static final String SOLICITACOES_VIGAS_COMPARTILHADAS =
      "/api/vigas-compartilhadas/solicitacoes";
  public static final String PILARES_COMPARTILHADOS =
      "/api/pilares-compartilhados/predimensionamento";

  private RotasApi() {}

  public static String perfil(UUID usuarioId) {
    return PERFIS + "/" + usuarioId;
  }

  public static String projetos(UUID usuarioId) {
    return perfil(usuarioId) + "/projetos";
  }

  public static String projeto(UUID usuarioId, UUID cenarioId) {
    return projetos(usuarioId) + "/" + cenarioId;
  }

  public static String versoes(UUID usuarioId, UUID cenarioId) {
    return projeto(usuarioId, cenarioId) + "/versoes";
  }

  public static String versaoAtual(UUID usuarioId, UUID cenarioId) {
    return versoes(usuarioId, cenarioId) + "/atual";
  }

  public static String selecionarVersao(UUID usuarioId, UUID cenarioId, UUID versaoId) {
    return versoes(usuarioId, cenarioId) + "/" + versaoId + "/atual";
  }
}
