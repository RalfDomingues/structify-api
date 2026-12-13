package io.github.ralfdomingues.structify.api.analisegeometrica;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ralfdomingues.structify.config.LimiteUsoCalculosPorConta;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.TipoAbertura;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.material.MaterialNaoEncontradoException;
import io.github.ralfdomingues.structify.dominio.regratecnica.NivelResultadoRegra;
import io.github.ralfdomingues.structify.dominio.regratecnica.ResultadoRegraTecnica;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import io.github.ralfdomingues.structify.dominio.viga.ResultadoViga;
import io.github.ralfdomingues.structify.service.analisegeometrica.AnaliseGeometricaService;
import io.github.ralfdomingues.structify.service.analisegeometrica.ComandoAnaliseGeometrica;
import io.github.ralfdomingues.structify.service.analisegeometrica.ResultadoCasoUsoAnaliseGeometrica;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AnaliseGeometricaController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(LimiteUsoCalculosPorConta.class)
class AnaliseGeometricaControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private AnaliseGeometricaService analiseGeometricaService;

  @BeforeEach
  void adaptarMockLegadoAoCasoDeUso() {
    when(analiseGeometricaService.executar(any()))
        .thenAnswer(
            invocacao -> {
              ComandoAnaliseGeometrica comando = invocacao.getArgument(0);
              if (comando.casaAraucaria() != null) {
                return new AnaliseGeometricaService().executar(comando);
              }
              ResultadoAnaliseGeometrica resultado;
              if (comando.viga() == null && comando.pilar() == null) {
                resultado =
                    analiseGeometricaService.analisar(
                        comando.comprimento(),
                        comando.altura(),
                        comando.espessura(),
                        comando.codigoMaterial(),
                        comando.aberturas());
              } else if (comando.pilar() == null) {
                resultado =
                    analiseGeometricaService.analisar(
                        comando.comprimento(),
                        comando.altura(),
                        comando.espessura(),
                        comando.codigoMaterial(),
                        comando.aberturas(),
                        comando.viga());
              } else {
                resultado =
                    analiseGeometricaService.analisar(
                        comando.comprimento(),
                        comando.altura(),
                        comando.espessura(),
                        comando.codigoMaterial(),
                        comando.aberturas(),
                        comando.viga(),
                        comando.pilar());
              }
              if (resultado == null) {
                resultado =
                    new AnaliseGeometricaService()
                        .analisar(
                            comando.comprimento(),
                            comando.altura(),
                            comando.espessura(),
                            comando.codigoMaterial(),
                            comando.aberturas(),
                            comando.viga(),
                            comando.pilar());
              }
              return new ResultadoCasoUsoAnaliseGeometrica(resultado, null);
            });
  }

  @Test
  void devolveInventarioDoPainelDeMadeiraNoContratoHttp() throws Exception {
    when(analiseGeometricaService.analisar(
            eq(new BigDecimal("4.00")),
            eq(new BigDecimal("3.00")),
            eq(new BigDecimal("0.10")),
            eq("TABUA_E_MATA_JUNTA"),
            eq(List.of())))
        .thenReturn(
            new AnaliseGeometricaService()
                .analisar(
                    new BigDecimal("4.00"),
                    new BigDecimal("3.00"),
                    new BigDecimal("0.10"),
                    "TABUA_E_MATA_JUNTA",
                    List.of()));
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{"comprimento":4.00,"altura":3.00,"espessura":0.10,
					 "codigoMaterial":"TABUA_E_MATA_JUNTA"}
					"""))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoVedacaoMadeira.areaTabuas")
                .value(12.00))
        .andExpect(
            jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoVedacaoMadeira.metrosMataJuntas")
                .value(78.00))
        .andExpect(
            jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoVedacaoMadeira.cargaLinearMedia")
                .isNumber());
  }

  @Test
  void deveReceberEDevolverPreDimensionamentoDaViga() throws Exception {
    EntradaViga entrada =
        new EntradaViga(new BigDecimal("0.12"), new BigDecimal("25"), null, null, null);
    ResultadoViga viga =
        new ResultadoViga(
            "VIGA-GEO-001",
            "VIGA-CARGA-001",
            new BigDecimal("4.00"),
            new BigDecimal("0.12"),
            new BigDecimal("0.40"),
            new BigDecimal("0.40"),
            new BigDecimal("25"),
            List.of(),
            new BigDecimal("3.16"),
            new BigDecimal("6.32"),
            new BigDecimal("6.32"),
            new BigDecimal("6.32"),
            new BigDecimal("6.32"),
            null,
            "NAO_VERIFICADO",
            "memória",
            "fontes",
            "limitações",
            null,
            null);
    when(analiseGeometricaService.analisar(
            eq(new BigDecimal("4.00")),
            eq(new BigDecimal("2.80")),
            eq(new BigDecimal("0.09")),
            eq("BLOCO_CERAMICO"),
            eq(List.of()),
            eq(entrada)))
        .thenReturn(
            new AnaliseGeometricaService()
                .analisar(
                    new BigDecimal("4.00"),
                    new BigDecimal("2.80"),
                    new BigDecimal("0.09"),
                    "BLOCO_CERAMICO",
                    List.of(),
                    entrada));

    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{"comprimento":4.00,"altura":2.80,"espessura":0.09,"codigoMaterial":"BLOCO_CERAMICO",
					 "viga":{"largura":0.12,"fck":25}}
					"""))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.codigoRegraGeometrica")
                .value("VIGA-GEO-001"))
        .andExpect(
            jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.alturaAdotada").value(0.40))
        .andExpect(
            jsonPath(
                    "$.distribuicaoEstrutural.paineis[0].resultadoViga.estadoVerificacaoEstrutural")
                .value("NAO_VERIFICADO"));
  }

  @Test
  void deveRetornarAnaliseGeometricaQuandoRequestForValido() throws Exception {
    when(analiseGeometricaService.analisar(
            eq(new BigDecimal("4.00")),
            eq(new BigDecimal("3.00")),
            eq(new BigDecimal("0.15")),
            eq("BLOCO_CERAMICO"),
            eq(List.of())))
        .thenReturn(
            new ResultadoAnaliseGeometrica(
                new BigDecimal("12.00"),
                new BigDecimal("1.80"),
                new BigDecimal("12.00"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("12.00"),
                "área total de aberturas = largura x altura x quantidade; área líquida = área bruta - área total de aberturas",
                new EstimativaMaterial(
                    "BLOCO_CERAMICO",
                    "Bloco cerâmico",
                    new BigDecimal("1.9800"),
                    "m³",
                    new BigDecimal("10.00"),
                    "volume da parede x (1 + percentual de perda)")));

    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{
					  "comprimento": 4.00,
					  "altura": 3.00,
					  "espessura": 0.15,
					  "codigoMaterial": "BLOCO_CERAMICO"
					}
					"""))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.area").value(12.00))
        .andExpect(jsonPath("$.volume").value(1.80))
        .andExpect(jsonPath("$.areaBruta").value(12.00))
        .andExpect(jsonPath("$.areaAberturas").value(0))
        .andExpect(jsonPath("$.areaLiquida").value(12.00))
        .andExpect(jsonPath("$.estimativaMaterial.codigoMaterial").value("BLOCO_CERAMICO"))
        .andExpect(jsonPath("$.estimativaMaterial.quantidade").value(1.9800))
        .andExpect(jsonPath("$.estimativaMaterial.unidade").value("m³"));
  }

  @Test
  void deveRetornarResultadoRastreavelDaRegraTecnica() throws Exception {
    when(analiseGeometricaService.analisar(
            eq(new BigDecimal("4.00")),
            eq(new BigDecimal("2.80")),
            eq(new BigDecimal("0.13")),
            eq("BLOCO_CERAMICO"),
            eq(List.of())))
        .thenReturn(
            new ResultadoAnaliseGeometrica(
                new BigDecimal("11.20"),
                new BigDecimal("1.456"),
                new BigDecimal("11.20"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("11.20"),
                "memoria geometrica",
                new EstimativaMaterial(
                    "BLOCO_CERAMICO",
                    "Bloco cerâmico",
                    new BigDecimal("1.6016"),
                    "m3",
                    new BigDecimal("10.00"),
                    "memoria da estimativa"),
                List.of(
                    new ResultadoRegraTecnica(
                        "CARGA_LINEAR_PAREDE_001",
                        "Ação linear preliminar da parede sobre eventual viga",
                        NivelResultadoRegra.INFORMACAO,
                        true,
                        "Carga linear preliminar calculada.",
                        new BigDecimal("1.96"),
                        "kN/m",
                        "q_PAR = q_p x H_p = 0.7 kN/m² x 2.80 m",
                        "ABNT NBR 6120:2019, Tabela 2 — Alvenarias, p. 11",
                        "Não dimensiona a viga.",
                        "2.0.0",
                        "Interpretação preliminar.",
                        "Combinação coberta pela fonte.",
                        "ABNT NBR 6120:2019 e ABNT NBR 6118:2023."))));

    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{
					  "comprimento": 4.00,
					  "altura": 2.80,
					  "espessura": 0.13,
					  "codigoMaterial": "BLOCO_CERAMICO"
					}
					"""))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.resultadosRegrasTecnicas[0].codigoRegra").value("CARGA_LINEAR_PAREDE_001"))
        .andExpect(jsonPath("$.resultadosRegrasTecnicas[0].nivel").value("INFORMACAO"))
        .andExpect(jsonPath("$.resultadosRegrasTecnicas[0].aplicavel").value(true))
        .andExpect(jsonPath("$.resultadosRegrasTecnicas[0].valor").value(1.96))
        .andExpect(jsonPath("$.resultadosRegrasTecnicas[0].unidade").value("kN/m"))
        .andExpect(
            jsonPath("$.resultadosRegrasTecnicas[0].fonte")
                .value("ABNT NBR 6120:2019, Tabela 2 — Alvenarias, p. 11"))
        .andExpect(jsonPath("$.resultadosRegrasTecnicas[0].versao").value("2.0.0"))
        .andExpect(
            jsonPath("$.resultadosRegrasTecnicas[0].interpretacao")
                .value("Interpretação preliminar."))
        .andExpect(
            jsonPath("$.resultadosRegrasTecnicas[0].motivoAplicabilidade")
                .value("Combinação coberta pela fonte."));
  }

  @Test
  void deveRetornarAnaliseGeometricaComAberturasQuandoRequestForValido() throws Exception {
    List<Abertura> aberturas =
        List.of(
            new Abertura(TipoAbertura.PORTA, new BigDecimal("0.80"), new BigDecimal("2.10"), 1),
            new Abertura(TipoAbertura.JANELA, new BigDecimal("1.20"), new BigDecimal("1.00"), 2));
    when(analiseGeometricaService.analisar(
            eq(new BigDecimal("4.00")),
            eq(new BigDecimal("3.00")),
            eq(new BigDecimal("0.15")),
            eq("BLOCO_CERAMICO"),
            eq(aberturas)))
        .thenReturn(
            new ResultadoAnaliseGeometrica(
                new BigDecimal("12.00"),
                new BigDecimal("1.188000"),
                new BigDecimal("12.00"),
                new BigDecimal("1.6800"),
                new BigDecimal("2.4000"),
                new BigDecimal("4.0800"),
                new BigDecimal("7.9200"),
                "área total de aberturas = largura x altura x quantidade; área líquida = área bruta - área total de aberturas",
                new EstimativaMaterial(
                    "BLOCO_CERAMICO",
                    "Bloco cerâmico",
                    new BigDecimal("1.3068"),
                    "m³",
                    new BigDecimal("10.00"),
                    "volume da parede x (1 + percentual de perda)")));

    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{
					  "comprimento": 4.00,
					  "altura": 3.00,
					  "espessura": 0.15,
					  "codigoMaterial": "BLOCO_CERAMICO",
					  "aberturas": [
					    { "tipo": "PORTA", "largura": 0.80, "altura": 2.10, "quantidade": 1 },
					    { "tipo": "JANELA", "largura": 1.20, "altura": 1.00, "quantidade": 2 }
					  ]
					}
					"""))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.areaBruta").value(12.00))
        .andExpect(jsonPath("$.areaPortas").value(1.6800))
        .andExpect(jsonPath("$.areaJanelas").value(2.4000))
        .andExpect(jsonPath("$.areaAberturas").value(4.0800))
        .andExpect(jsonPath("$.areaLiquida").value(7.9200))
        .andExpect(jsonPath("$.estimativaMaterial.quantidade").value(1.3068))
        .andExpect(
            jsonPath("$.memoriaCalculoAberturas")
                .value(
                    "área total de aberturas = largura x altura x quantidade; área líquida = área bruta - área total de aberturas"));
  }

  @Test
  void deveRetornarErroQuandoComprimentoNaoForInformado() throws Exception {
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{
					  "altura": 3.00,
					  "espessura": 0.15,
					  "codigoMaterial": "BLOCO_CERAMICO"
					}
					"""))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos[0].campo").value("comprimento"))
        .andExpect(jsonPath("$.campos[0].mensagem").value("comprimento é obrigatório"));

    verifyNoInteractions(analiseGeometricaService);
  }

  @Test
  void deveRetornarErroQuandoAlturaNaoForInformada() throws Exception {
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{
					  "comprimento": 4.00,
					  "espessura": 0.15,
					  "codigoMaterial": "BLOCO_CERAMICO"
					}
					"""))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos[0].campo").value("altura"))
        .andExpect(jsonPath("$.campos[0].mensagem").value("altura é obrigatória"));

    verifyNoInteractions(analiseGeometricaService);
  }

  @Test
  void deveRetornarErroQuandoEspessuraNaoForInformada() throws Exception {
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{
					  "comprimento": 4.00,
					  "altura": 3.00,
					  "codigoMaterial": "BLOCO_CERAMICO"
					}
					"""))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos[0].campo").value("espessura"))
        .andExpect(jsonPath("$.campos[0].mensagem").value("espessura é obrigatória"));

    verifyNoInteractions(analiseGeometricaService);
  }

  @Test
  void deveRetornarErroQuandoComprimentoForMenorOuIgualAZero() throws Exception {
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{
					  "comprimento": 0,
					  "altura": 3.00,
					  "espessura": 0.15,
					  "codigoMaterial": "BLOCO_CERAMICO"
					}
					"""))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos[0].campo").value("comprimento"))
        .andExpect(jsonPath("$.campos[0].mensagem").value("comprimento deve ser maior que zero"));

    verifyNoInteractions(analiseGeometricaService);
  }

  @Test
  void deveRetornarErroQuandoAlturaForMenorOuIgualAZero() throws Exception {
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{
					  "comprimento": 4.00,
					  "altura": 0,
					  "espessura": 0.15,
					  "codigoMaterial": "BLOCO_CERAMICO"
					}
					"""))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos[0].campo").value("altura"))
        .andExpect(jsonPath("$.campos[0].mensagem").value("altura deve ser maior que zero"));

    verifyNoInteractions(analiseGeometricaService);
  }

  @Test
  void deveRetornarErroQuandoEspessuraForMenorOuIgualAZero() throws Exception {
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{
					  "comprimento": 4.00,
					  "altura": 3.00,
					  "espessura": 0,
					  "codigoMaterial": "BLOCO_CERAMICO"
					}
					"""))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos[0].campo").value("espessura"))
        .andExpect(jsonPath("$.campos[0].mensagem").value("espessura deve ser maior que zero"));

    verifyNoInteractions(analiseGeometricaService);
  }

  @Test
  void deveRetornarErroQuandoMaterialNaoForInformado() throws Exception {
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{
					  "comprimento": 4.00,
					  "altura": 3.00,
					  "espessura": 0.15
					}
					"""))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos[0].campo").value("codigoMaterial"))
        .andExpect(jsonPath("$.campos[0].mensagem").value("material é obrigatório"));

    verifyNoInteractions(analiseGeometricaService);
  }

  @Test
  void deveRetornarErroQuandoMaterialNaoExistir() throws Exception {
    when(analiseGeometricaService.analisar(
            eq(new BigDecimal("4.00")),
            eq(new BigDecimal("3.00")),
            eq(new BigDecimal("0.15")),
            eq("MATERIAL_INVALIDO"),
            eq(List.of())))
        .thenThrow(new MaterialNaoEncontradoException("MATERIAL_INVALIDO"));

    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{
					  "comprimento": 4.00,
					  "altura": 3.00,
					  "espessura": 0.15,
					  "codigoMaterial": "MATERIAL_INVALIDO"
					}
					"""))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.mensagem").value("Material não reconhecido"));
  }

  @Test
  void deveRetornarErroQuandoAberturaTiverQuantidadeInvalida() throws Exception {
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{
					  "comprimento": 4.00,
					  "altura": 3.00,
					  "espessura": 0.15,
					  "codigoMaterial": "BLOCO_CERAMICO",
					  "aberturas": [
					    { "tipo": "PORTA", "largura": 0.80, "altura": 2.10, "quantidade": 0 }
					  ]
					}
					"""))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos[0].campo").value("aberturas[0].quantidade"))
        .andExpect(
            jsonPath("$.campos[0].mensagem")
                .value("quantidade da abertura deve ser maior que zero"));

    verifyNoInteractions(analiseGeometricaService);
  }

  @Test
  void deveRejeitarQuantidadeDeAberturasAcimaDoLimiteAntesDoCalculo() throws Exception {
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{
					  "comprimento": 4,
					  "altura": 3,
					  "espessura": 0.15,
					  "codigoMaterial": "BLOCO_CERAMICO",
					  "aberturas": [
					    { "tipo": "PORTA", "largura": 0.8, "altura": 2.1, "quantidade": 51 },
					    { "tipo": "JANELA", "largura": 0.8, "altura": 1.2, "quantidade": 50 }
					  ]
					}
					"""))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos[0].campo").value("quantidadeTotalAberturasValida"));

    verifyNoInteractions(analiseGeometricaService);
  }

  @Test
  void deveRejeitarComprimentoQueExcedeOTetoAntesDoCalculo() throws Exception {
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{"comprimento":1001,"altura":3,"espessura":0.15,"codigoMaterial":"BLOCO_CERAMICO"}
					"""))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos[0].campo").value("comprimento"));

    verifyNoInteractions(analiseGeometricaService);
  }

  @Test
  void deveRetornarErroQuandoAreaDasAberturasForMaiorQueAreaDaParede() throws Exception {
    when(analiseGeometricaService.analisar(
            eq(new BigDecimal("2.00")),
            eq(new BigDecimal("2.00")),
            eq(new BigDecimal("0.15")),
            eq("BLOCO_CERAMICO"),
            eq(
                List.of(
                    new Abertura(
                        TipoAbertura.PORTA, new BigDecimal("3.00"), new BigDecimal("2.00"), 1)))))
        .thenThrow(
            new AnaliseGeometricaInvalidaException(
                "A área total de aberturas não pode ser maior que a área da parede"));

    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{
					  "comprimento": 2.00,
					  "altura": 2.00,
					  "espessura": 0.15,
					  "codigoMaterial": "BLOCO_CERAMICO",
					  "aberturas": [
					    { "tipo": "PORTA", "largura": 3.00, "altura": 2.00, "quantidade": 1 }
					  ]
					}
					"""))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.mensagem")
                .value("A área total de aberturas não pode ser maior que a área da parede"));
  }
}
