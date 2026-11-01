package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.dominio.madeira.AnaliseCasaAraucaria;
import io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class AnaliseGeometricaService {

  private final ExecutadorAnaliseGeometricaParede executadorAnalise =
      new ExecutadorAnaliseGeometricaParede();
  private final AnalisadorCasaAraucaria analisadorCasaAraucaria = new AnalisadorCasaAraucaria();
  private final ReconciliadorAnaliseCasaAraucaria reconciliadorCasaAraucaria =
      new ReconciliadorAnaliseCasaAraucaria();

  /** Executa uma análise completa sem depender dos modelos da camada HTTP. */
  public ResultadoCasoUsoAnaliseGeometrica executar(ComandoAnaliseGeometrica comando) {
    Objects.requireNonNull(comando, "comando");
    ResultadoAnaliseGeometrica resultado =
        analisar(
            comando.comprimento(),
            comando.altura(),
            comando.espessura(),
            comando.codigoMaterial(),
            comando.aberturas(),
            comando.viga(),
            comando.pilar(),
            comando.casaAraucaria() == null ? comando.posicoesApoiosIntermediarios() : List.of());
    if (comando.casaAraucaria() == null) {
      return new ResultadoCasoUsoAnaliseGeometrica(resultado, null);
    }

    ResultadoCasaAraucaria casa =
        calcularCasaAraucaria(
            comando.comprimento(),
            comando.altura(),
            comando.espessura(),
            comando.codigoMaterial(),
            comando.aberturas(),
            comando.casaAraucaria().larguraPilar(),
            true,
            comando.casaAraucaria().piso(),
            comando.casaAraucaria().cargaPisoCompartilhadoPermanente(),
            comando.casaAraucaria().cargaPisoCompartilhadoVariavel(),
            comando.posicoesApoiosIntermediarios());
    resultado =
        reconciliarCasaAraucaria(
            resultado, comando.comprimento(), comando.altura(), comando.espessura(), casa);
    return new ResultadoCasoUsoAnaliseGeometrica(resultado, casa);
  }

  public ResultadoCasaAraucaria calcularCasaAraucaria(
      BigDecimal comprimento,
      BigDecimal altura,
      BigDecimal espessura,
      String codigoMaterial,
      List<Abertura> aberturas,
      BigDecimal larguraPilar,
      boolean incluirEsteiosIntermediarios,
      AnaliseCasaAraucaria.EntradaPiso piso) {
    return calcularCasaAraucaria(
        comprimento,
        altura,
        espessura,
        codigoMaterial,
        aberturas,
        larguraPilar,
        incluirEsteiosIntermediarios,
        piso,
        null,
        null);
  }

  public ResultadoCasaAraucaria calcularCasaAraucaria(
      BigDecimal comprimento,
      BigDecimal altura,
      BigDecimal espessura,
      String codigoMaterial,
      List<Abertura> aberturas,
      BigDecimal larguraPilar,
      boolean incluirEsteiosIntermediarios,
      AnaliseCasaAraucaria.EntradaPiso piso,
      BigDecimal cargaPermanente,
      BigDecimal cargaVariavel) {
    return calcularCasaAraucaria(
        comprimento,
        altura,
        espessura,
        codigoMaterial,
        aberturas,
        larguraPilar,
        incluirEsteiosIntermediarios,
        piso,
        cargaPermanente,
        cargaVariavel,
        List.of());
  }

  public ResultadoCasaAraucaria calcularCasaAraucaria(
      BigDecimal comprimento,
      BigDecimal altura,
      BigDecimal espessura,
      String codigoMaterial,
      List<Abertura> aberturas,
      BigDecimal larguraPilar,
      boolean incluirEsteiosIntermediarios,
      AnaliseCasaAraucaria.EntradaPiso piso,
      BigDecimal cargaPermanente,
      BigDecimal cargaVariavel,
      List<BigDecimal> apoiosIntermediarios) {
    return analisadorCasaAraucaria.analisar(
        comprimento,
        altura,
        espessura,
        codigoMaterial,
        aberturas,
        larguraPilar,
        incluirEsteiosIntermediarios,
        piso,
        cargaPermanente,
        cargaVariavel,
        apoiosIntermediarios);
  }

  public ResultadoAnaliseGeometrica reconciliarCasaAraucaria(
      ResultadoAnaliseGeometrica base,
      BigDecimal comprimento,
      BigDecimal altura,
      BigDecimal espessura,
      ResultadoCasaAraucaria casa) {
    return reconciliadorCasaAraucaria.reconciliar(base, comprimento, altura, espessura, casa);
  }

  public ResultadoAnaliseGeometrica analisar(
      BigDecimal comprimento, BigDecimal altura, BigDecimal espessura, String codigoMaterial) {
    return analisar(comprimento, altura, espessura, codigoMaterial, List.of());
  }

  public ResultadoAnaliseGeometrica analisar(
      BigDecimal comprimento,
      BigDecimal altura,
      BigDecimal espessura,
      String codigoMaterial,
      List<Abertura> aberturas) {
    return analisar(comprimento, altura, espessura, codigoMaterial, aberturas, null, null);
  }

  public ResultadoAnaliseGeometrica analisar(
      BigDecimal comprimento,
      BigDecimal altura,
      BigDecimal espessura,
      String codigoMaterial,
      List<Abertura> aberturas,
      EntradaViga entradaViga) {
    return analisar(comprimento, altura, espessura, codigoMaterial, aberturas, entradaViga, null);
  }

  public ResultadoAnaliseGeometrica analisar(
      BigDecimal comprimento,
      BigDecimal altura,
      BigDecimal espessura,
      String codigoMaterial,
      List<Abertura> aberturas,
      EntradaViga entradaViga,
      EntradaPilar entradaPilar) {
    return analisar(
        comprimento,
        altura,
        espessura,
        codigoMaterial,
        aberturas,
        entradaViga,
        entradaPilar,
        List.of());
  }

  public ResultadoAnaliseGeometrica analisar(
      BigDecimal comprimento,
      BigDecimal altura,
      BigDecimal espessura,
      String codigoMaterial,
      List<Abertura> aberturas,
      EntradaViga entradaViga,
      EntradaPilar entradaPilar,
      List<BigDecimal> posicoesApoiosIntermediarios) {
    return executadorAnalise.analisar(
        comprimento,
        altura,
        espessura,
        codigoMaterial,
        aberturas,
        entradaViga,
        entradaPilar,
        posicoesApoiosIntermediarios);
  }
}
