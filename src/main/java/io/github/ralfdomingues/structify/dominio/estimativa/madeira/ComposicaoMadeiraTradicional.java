package io.github.ralfdomingues.structify.dominio.estimativa.madeira;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.estimativa.*;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Vedacao da Casa de Araucaria: estrutura e piso possuem inventarios separados. */
public class ComposicaoMadeiraTradicional {
  private static final String FONTE =
      "Szucs e Batista (2007), Casa de Araucaria, p. 800; "
          + "Batista (2007), sec. 3.5.2-3.5.5. Secao de referencia da mata-junta de 6 x 1,2 cm "
          + "adotada provisoriamente da variante de Zani (2013) para parede de 10 cm; "
          + "as demais bitolas sao escaladas por hipotese didatica, pendente de confirmacao para Curitiba.";

  public static InventarioVedacaoMadeira.Parametros parametros(Parede parede) {
    return PerfilVedacaoMadeira.parametros(parede);
  }

  public EstimativaMaterial estimar(Parede parede, List<Abertura> aberturas, Material material) {
    var inventario = InventarioVedacaoMadeira.calcular(parede, aberturas, parametros(parede));
    return estimar(parede, material, inventario, "");
  }

  public EstimativaMaterial estimar(
      Parede parede,
      Material material,
      InventarioVedacaoMadeira.Resultado inventario,
      String complementoMemoria) {
    BigDecimal tabuasEquivalentes =
        inventario
            .areaTabuas()
            .divide(
                PerfilVedacaoMadeira.moduloTabua().multiply(parede.altura()),
                8,
                RoundingMode.HALF_UP)
            .setScale(0, RoundingMode.CEILING);
    BigDecimal mataJuntasEquivalentes = BigDecimal.valueOf(inventario.quantidadeMataJuntas());
    var perfil = parametros(parede);
    String bitolaTabuaCm =
        perfil
            .espessuraTabua()
            .multiply(new BigDecimal("100"))
            .stripTrailingZeros()
            .toPlainString();
    String bitolaMataJuntaCm =
        perfil
            .espessuraMataJunta()
            .multiply(new BigDecimal("100"))
            .stripTrailingZeros()
            .toPlainString();
    return new EstimativaMaterial(
        material.codigo(),
        material.nome(),
        tabuasEquivalentes,
        "un",
        material.percentualPerda(),
        "Fechamento de uma camada de tabuas verticais, com mata-juntas nas faces interna e externa. "
            + FONTE
            + " Espessura informada da parede: "
            + parede
                .espessura()
                .multiply(new BigDecimal("100"))
                .stripTrailingZeros()
                .toPlainString()
            + " cm. Perfil proporcional adotado: tábua de "
            + bitolaTabuaCm
            + " cm e mata-juntas de "
            + bitolaMataJuntaCm
            + " cm de espessura; 10 cm de parede correspondem à composição de referência "
            + "de 2,5 cm e 1,2 cm. Os volumes e o peso próprio usam essas seções físicas."
            + " Pilares, vigas e piso superior nao fazem parte do quantitativo da vedacao."
            + (complementoMemoria == null || complementoMemoria.isBlank()
                ? ""
                : " " + complementoMemoria),
        List.of(
            new EstimativaComponente(
                NomesComponentesMadeira.TABUAS_FECHAMENTO,
                tabuasEquivalentes,
                "un",
                "Área líquida / (0,30 m × altura), arredondada para cima; espessura adotada da tábua "
                    + bitolaTabuaCm
                    + " cm; volume instalado "
                    + inventario.volumeTabuas().toPlainString()
                    + " m³. "
                    + FONTE,
                "NENHUMA_PERDA_CONSIDERADA",
                null,
                "Não se aplica",
                "Sem reserva de compra"),
            new EstimativaComponente(
                NomesComponentesMadeira.MATA_JUNTAS_DUAS_FACES,
                mataJuntasEquivalentes,
                "un",
                inventario.quantidadeMataJuntas()
                    + " trechos físicos do inventário; "
                    + inventario.metrosMataJuntas().toPlainString()
                    + " m instalados; espessura adotada "
                    + bitolaMataJuntaCm
                    + " cm; volume "
                    + inventario.volumeMataJuntas().toPlainString()
                    + " m³. "
                    + FONTE,
                "NENHUMA_PERDA_CONSIDERADA",
                null,
                "Não se aplica",
                "Sem reserva de compra")));
  }
}
