package io.github.ralfdomingues.structify.dominio.viga;

import java.math.BigDecimal;

/**
 * Dimensiona uma armadura inferior proposta e calcula a resistencia da secao retangular em flexao
 * simples.
 */
public final class CalculadoraResistenciaFlexaoConcreto {
  private final BuscadorArmaduraFlexaoConcreto buscadorArmadura =
      new BuscadorArmaduraFlexaoConcreto();
  private final ValidadorEntradaFlexaoConcreto validadorEntrada =
      new ValidadorEntradaFlexaoConcreto();
  private final PreparadorSecaoFlexaoConcreto preparadorSecao = new PreparadorSecaoFlexaoConcreto();
  private final MontadorResultadoFlexaoConcreto montadorResultado =
      new MontadorResultadoFlexaoConcreto();

  public Resultado calcular(
      BigDecimal larguraM,
      BigDecimal alturaM,
      BigDecimal fckMPa,
      BigDecimal momentoPermanenteEstruturalKNm,
      BigDecimal momentoPermanenteOutrosKNm,
      BigDecimal momentoVariavelKNm) {
    return calcular(
        larguraM,
        alturaM,
        fckMPa,
        momentoPermanenteEstruturalKNm,
        momentoPermanenteOutrosKNm,
        momentoVariavelKNm,
        null);
  }

  public Resultado calcular(
      BigDecimal larguraM,
      BigDecimal alturaM,
      BigDecimal fckMPa,
      BigDecimal momentoPermanenteEstruturalKNm,
      BigDecimal momentoPermanenteOutrosKNm,
      BigDecimal momentoVariavelKNm,
      BigDecimal vaoM) {
    validadorEntrada.validar(
        larguraM,
        alturaM,
        fckMPa,
        momentoPermanenteEstruturalKNm,
        momentoPermanenteOutrosKNm,
        momentoVariavelKNm);
    if (!validadorEntrada.fckAdmitido(fckMPa))
      return montadorResultado.incompleto(
          "O perfil foi delimitado para classes C20 a C50, em intervalos normativos de 5 MPa.");

    BigDecimal md =
        momentoPermanenteEstruturalKNm
            .multiply(new BigDecimal("1.35"))
            .add(momentoPermanenteOutrosKNm.multiply(new BigDecimal("1.50")))
            .add(momentoVariavelKNm.multiply(new BigDecimal("1.50")));
    return calcularSecao(larguraM, alturaM, fckMPa, md, vaoM);
  }

  /** Recebe o máximo da combinação já aplicada ao perfil de cargas de um tramo. */
  public Resultado calcularParaMomentoDeCalculo(
      BigDecimal larguraM,
      BigDecimal alturaM,
      BigDecimal fckMPa,
      BigDecimal momentoDeCalculoKNm,
      BigDecimal vaoM) {
    validadorEntrada.validar(
        larguraM, alturaM, fckMPa, BigDecimal.ZERO, BigDecimal.ZERO, momentoDeCalculoKNm);
    if (!validadorEntrada.fckAdmitido(fckMPa))
      return montadorResultado.incompleto(
          "O perfil foi delimitado para classes C20 a C50, em intervalos normativos de 5 MPa.");
    return calcularSecao(larguraM, alturaM, fckMPa, momentoDeCalculoKNm, vaoM);
  }

  private Resultado calcularSecao(
      BigDecimal larguraM, BigDecimal alturaM, BigDecimal fckMPa, BigDecimal md, BigDecimal vaoM) {
    var secao = preparadorSecao.preparar(larguraM, alturaM, fckMPa);
    BigDecimal b = secao.larguraMm();
    BigDecimal h = secao.alturaMm();
    BigDecimal fcd = secao.fcd();
    BigDecimal fyd = secao.fyd();
    BigDecimal asMin = secao.areaMinima();
    var candidato = buscadorArmadura.buscar(b, h, fcd, fyd, asMin, md);
    return candidato
        .map(c -> montadorResultado.montar(md, vaoM, fcd, fyd, asMin, c))
        .orElseGet(
            () ->
                montadorResultado.incompleto(
                    "A seção não acomoda uma armadura CA-50 proposta em camadas inferiores que satisfaça resistência, ductilidade e armadura mínima sob o perfil interno adotado."));
  }

  public record Resultado(
      String estado,
      String perfil,
      BigDecimal momentoSolicitanteKNm,
      BigDecimal momentoResistenteKNm,
      BigDecimal areaAcoMm2,
      BigDecimal diametroBarrasMm,
      Integer quantidadeBarras,
      Integer camadas,
      BigDecimal profundidadeEfetivaMm,
      BigDecimal fcdMPa,
      BigDecimal fydMPa,
      BigDecimal areaMinimaMm2,
      BigDecimal profundidadeLinhaNeutraMm,
      boolean secaoAtende,
      BigDecimal cargaSolicitanteEquivalenteKN,
      BigDecimal limiteCargaEquivalenteKN,
      String fonte,
      String limitacoes) {}
}
