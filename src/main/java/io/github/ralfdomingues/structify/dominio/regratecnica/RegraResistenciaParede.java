package io.github.ralfdomingues.structify.dominio.regratecnica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;

/** Estima compressão axial de um metro de vedação com perfis experimentais de referência. */
public final class RegraResistenciaParede {
  public static final String CODIGO = "RESISTENCIA_PAREDE_001";
  private final AvaliadorResistenciaVedacaoMadeira avaliadorMadeira =
      new AvaliadorResistenciaVedacaoMadeira();
  private final AvaliadorResistenciaAlvenaria avaliadorAlvenaria =
      new AvaliadorResistenciaAlvenaria();

  public ResultadoRegraTecnica avaliar(
      Parede parede, Material material, BigDecimal cargaLinearCaracteristica) {
    if (cargaLinearCaracteristica == null || cargaLinearCaracteristica.signum() < 0) {
      return incompleto(
          parede, material, "A carga linear caracteristica da vedacao nao esta disponivel.");
    }
    if (material != Material.TABUA_E_MATA_JUNTA) {
      return avaliadorAlvenaria.avaliar(
          parede, material, cargaLinearCaracteristica, perfil(parede, material));
    }
    return avaliadorMadeira.avaliar(
        parede, cargaLinearCaracteristica, perfil(parede, Material.TABUA_E_MATA_JUNTA));
  }

  private ResultadoRegraTecnica incompleto(Parede parede, Material material, String motivo) {
    return new ResultadoRegraTecnica(
        CODIGO,
        "Resistencia da vedacao",
        NivelResultadoRegra.ATENCAO,
        false,
        motivo,
        null,
        "kN/m",
        motivo,
        fonte(material),
        limitacoes(material),
        "1.1.0",
        "Os dados atuais nao permitem formar um limite resistente compativel.",
        motivo,
        fonte(material),
        "DADOS INSUFICIENTES",
        "NAO_VERIFICADO",
        "Capacidade resistente da vedacao",
        perfil(parede, material),
        "Base da vedacao",
        "RESISTENCIA — DADOS INSUFICIENTES");
  }

  private String perfil(Parede parede, Material material) {
    String espessuraCm =
        parede
            .espessura()
            .multiply(new BigDecimal("100"))
            .stripTrailingZeros()
            .toPlainString()
            .replace('.', ',');
    return switch (material) {
      case BLOCO_CERAMICO ->
          "Parede de blocos ceramicos; espessura geometrica " + espessuraCm + " cm";
      case BLOCO_CONCRETO ->
          "Parede de blocos de concreto; espessura geometrica " + espessuraCm + " cm";
      case TABUA_E_MATA_JUNTA -> "Vedacao de tabuas e mata-juntas da Casa de Araucaria";
    };
  }

  private String fonte(Material material) {
    return switch (material) {
      case BLOCO_CERAMICO ->
          "ABNT NBR 15270-1:2023, requisitos de resistencia a compressao de blocos de vedacao com furos horizontais";
      case BLOCO_CONCRETO ->
          "ABNT NBR 6136, classe C; SINAPI, composicoes 87447/87453 para bloco vazado de concreto 9 x 19 x 39 cm";
      case TABUA_E_MATA_JUNTA ->
          "ABNT NBR 7190-1:2022, Tabela 3 e 6.3.3; Batista (2007), secao de tabua da Casa de Araucaria";
    };
  }

  private String limitacoes(Material material) {
    return material == Material.TABUA_E_MATA_JUNTA
        ? "Sem limite numerico: as tabuas de fechamento nao sao tratadas como parede estrutural. A resistencia das pecas do caminho de cargas e verificada separadamente."
        : "Sem limite numerico: fbk caracteriza a unidade, nao a parede acabada. Exibir um valor exigiria dados do conjunto e um modelo resistente aplicavel.";
  }
}
