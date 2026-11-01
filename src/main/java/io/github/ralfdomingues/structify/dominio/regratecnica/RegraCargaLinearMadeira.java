package io.github.ralfdomingues.structify.dominio.regratecnica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import java.util.List;

/** Regra de ação linear pelo peso próprio da vedação de madeira instalada. */
public final class RegraCargaLinearMadeira {
  private final CalculadoraAcaoLinearMadeira calculadora = new CalculadoraAcaoLinearMadeira();

  public ResultadoRegraTecnica avaliar(Parede parede, List<Abertura> aberturas) {
    var calculo = calculadora.calcular(parede, aberturas);
    return new ResultadoRegraTecnica(
        "CARGA_LINEAR_MADEIRA_001",
        "Ação linear média do peso próprio da parede de madeira",
        NivelResultadoRegra.INFORMACAO,
        true,
        "Ação linear média calculada pelo peso próprio dos componentes instalados da composição de madeira.",
        calculo.acaoLinear(),
        "kN/m",
        "V tábuas = "
            + calculo.volumeTabuas()
            + " m³; V mata-juntas = "
            + calculo.volumeMataJuntas()
            + " m³; V total instalado da vedação = "
            + calculo.volumeTotal()
            + " m³; peso = V total × 5,3955 kN/m³ = "
            + calculo.pesoTotal()
            + " kN; ação linear média = peso / "
            + parede.comprimento().toPlainString()
            + " m = "
            + calculo.acaoLinear().toPlainString()
            + " kN/m.",
        "ABNT NBR 6120:2019, itens 5.2 e 5.3; Szucs e Batista (2007), Casa de Araucária; Batista (2007), sec. 3.5; IPT, ficha pinho-do-paraná",
        "Estimativa de peso próprio somente da vedação, não de resistência. Usa pinho-do-paraná a 5,3955 kN/m³ (densidade aparente de 550 kg/m³ a 15% de umidade). A seção da mata-junta de 6 x 1,2 cm é hipótese provisória tomada de outra variante. Vigas, pilares, barrotes e piso superior não estão nesta parcela; cada um requer cálculo separado.",
        "2.1.0",
        "O resultado representa a ação permanente média do peso da própria parede sobre eventual apoio. Não representa capacidade resistente ou dimensionamento.",
        "A tábua de 30 x 2,5 cm é descrita para a Casa de Araucária; a seção da mata-junta permanece hipótese provisória.",
        "A densidade aparente de 550 kg/m³ do pinho-do-paraná (IPT, a 15% de umidade) foi convertida por 9,81 m/s². Não determina classe resistente ou seção segura.",
        "APLICÁVEL COM HIPÓTESE GEOMÉTRICA",
        "NÃO VERIFICADO",
        "Ação permanente linear média",
        "Parede de madeira como carga sobre eventual viga",
        "Comprimento total da parede",
        "SOLICITAÇÃO — PARCELA DO PESO PRÓPRIO DA VEDAÇÃO");
  }
}
