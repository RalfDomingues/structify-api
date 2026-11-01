package io.github.ralfdomingues.structify.dominio.pilar;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.viga.ResultadoViga;
import java.math.BigDecimal;
import java.util.List;

/**
 * PILAR-GEO-001. Fontes: Melo (2013), equações 16 e 17 e apêndice A; ABNT NBR 8681:2003, versão
 * corrigida 2004, 5.1.3 e tabelas 1 e 4; ABNT NBR 6118:2023, 13.2.3; ABNT NBR 6120:2019, Tabela 1.
 */
public class CalculadoraPilarConcreto {
  private final CalculadoraResistenciaCompressaoConcreto calculadoraResistencia =
      new CalculadoraResistenciaCompressaoConcreto();
  private final MontadorAcoesCaracteristicasPilar montadorAcoesVigas =
      new MontadorAcoesCaracteristicasPilar();
  private final ValidadorEntradaPilarConcreto validadorEntrada =
      new ValidadorEntradaPilarConcreto();
  private final CalculadorParametrosDimensionamentoPilar calculadorParametros =
      new CalculadorParametrosDimensionamentoPilar(validadorEntrada);
  private final BuscadorSecaoPilarConcreto buscadorSecao = new BuscadorSecaoPilarConcreto();
  private final CalculadorAcoesDimensionamentoPilar calculadorAcoesDimensionamento =
      new CalculadorAcoesDimensionamentoPilar();
  private final MontadorResultadoPilarConcreto montadorResultado =
      new MontadorResultadoPilarConcreto();

  private static final BigDecimal GAMMA_CONCRETO_MOLDADO_LOCAL = new BigDecimal("1.35");

  public ResultadoPilar calcular(EntradaPilar entrada, ResultadoViga viga) {
    return calcular(entrada, List.of(viga));
  }

  public ResultadoPilar calcular(EntradaPilar entrada, List<ResultadoViga> vigas) {
    if (vigas == null || vigas.isEmpty())
      throw new AnaliseGeometricaInvalidaException("O pilar exige ao menos uma viga conectada");
    var acoesVigas = montadorAcoesVigas.montar(vigas);
    return calcular(entrada, acoesVigas.fck(), acoesVigas.acoes());
  }

  public ResultadoPilar calcular(
      EntradaPilar entrada, BigDecimal fck, List<AcaoCaracteristicaPilar> acoes) {
    if (acoes == null || acoes.isEmpty())
      throw new AnaliseGeometricaInvalidaException("O pilar exige ao menos uma ação conectada");
    validadorEntrada.validar(entrada, fck);
    var parametros = calculadorParametros.calcular(entrada, fck);
    BigDecimal menorDimensao = parametros.menorDimensao();
    BigDecimal gammaN = parametros.gammaN();
    BigDecimal gammaCorrecao = parametros.gammaCorrecao();
    BigDecimal sigma = parametros.sigmaKNM2();

    var resultadoAcoes = calculadorAcoesDimensionamento.calcular(acoes);
    List<ParcelaSolicitacaoPilar> parcelas = new java.util.ArrayList<>(resultadoAcoes.parcelas());
    BigDecimal solicitacaoViga = resultadoAcoes.solicitacao();

    var secao =
        buscadorSecao.buscar(
            entrada.alturaLivre(), menorDimensao, solicitacaoViga, gammaN, gammaCorrecao, sigma);
    parcelas.add(
        new ParcelaSolicitacaoPilar(
            "PESO_PROPRIO_PILAR",
            "Peso próprio do trecho do pilar",
            secao.pesoProprio(),
            GAMMA_CONCRETO_MOLDADO_LOCAL,
            secao.pesoProprio().multiply(GAMMA_CONCRETO_MOLDADO_LOCAL),
            "kN",
            "PERMANENTE",
            false));

    var comparacaoCarga =
        calculadoraResistencia.calcular(secao.solicitacaoTotal(), secao.areaAdotada(), fck);
    return montadorResultado.montar(
        entrada,
        menorDimensao,
        gammaCorrecao,
        gammaN,
        solicitacaoViga,
        secao,
        parcelas,
        comparacaoCarga);
  }
}
