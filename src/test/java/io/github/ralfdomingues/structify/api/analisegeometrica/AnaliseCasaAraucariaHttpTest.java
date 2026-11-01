package io.github.ralfdomingues.structify.api.analisegeometrica;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AnaliseCasaAraucariaHttpTest {
  @Autowired MockMvc mockMvc;

  @Test
  void naoDeveCriarEsteiosOcultosQuandoEstruturaNaoForInformada() throws Exception {
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{"comprimento":8,"altura":3,"espessura":0.10,
					 "codigoMaterial":"TABUA_E_MATA_JUNTA"}
					"""))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.casaAraucaria").doesNotExist())
        .andExpect(jsonPath("$.distribuicaoEstrutural.quantidadePilares").value(0));
  }

  @Test
  void deveCalcularEsteiosSemReceberLarguraNoContrato() throws Exception {
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{"comprimento":8,"altura":3,"espessura":0.10,
					 "codigoMaterial":"TABUA_E_MATA_JUNTA",
					 "estruturaMadeira":{}}
					"""))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.casaAraucaria.inventarioEstrutura.pecas[4].larguraSecao").value(0.10))
        .andExpect(
            jsonPath("$.casaAraucaria.inventarioEstrutura.pecas[4].alturaOuProfundidadeSecao")
                .value(0.10));
  }

  @Test
  void deveExporEstruturaEPisoDeMadeiraSemConcreto() throws Exception {
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{"comprimento":8,"altura":3,"espessura":0.10,
					 "codigoMaterial":"TABUA_E_MATA_JUNTA",
					 "estruturaMadeira":{"larguraPilar":0.19,
					   "pisoSuperior":{"profundidade":3,"espessura":0.025,
					      "tipoUso":"RESIDENCIAL_GERAL"}}}
					"""))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.casaAraucaria.paineis.length()").value(2))
        .andExpect(jsonPath("$.casaAraucaria.inventarioEstrutura.pecas.length()").value(7))
        .andExpect(jsonPath("$.casaAraucaria.pisoSuperior.barrotes.length()").value(16))
        .andExpect(jsonPath("$.estimativaMaterial.quantidade").value(26))
        .andExpect(jsonPath("$.estimativaMaterial.componentes[0].quantidade").value(26))
        .andExpect(jsonPath("$.consolidacaoMateriais.totais[0].quantidade").value(26))
        .andExpect(
            jsonPath("$.casaAraucaria.solicitacoes.frechais[0].estadoVerificacaoEstrutural")
                .value("NAO_VERIFICADO"))
        .andExpect(
            jsonPath("$.casaAraucaria.solicitacoes.baldrames[0].resistenciaFlexao.estado")
                .value("CALCULADO_COMPARAVEL"))
        .andExpect(
            jsonPath(
                    "$.casaAraucaria.solicitacoes.frechais[0].resistenciaFlexao.limiteCargaEquivalenteKN")
                .isNumber())
        .andExpect(
            jsonPath(
                    "$.casaAraucaria.pisoSuperior.barrotes[0].solicitacao.resistenciaFlexao.cargaSolicitanteEquivalenteKN")
                .isNumber())
        .andExpect(
            jsonPath(
                    "$.casaAraucaria.pisoSuperior.barrotes[0].solicitacao.resistenciaFlexao.limiteCargaEquivalenteKN")
                .isNumber())
        .andExpect(
            jsonPath(
                    "$.casaAraucaria.pisoSuperior.solicitacaoAssoalho.resistenciaFlexao.cargaSolicitanteEquivalenteKN")
                .isNumber())
        .andExpect(
            jsonPath(
                    "$.casaAraucaria.pisoSuperior.solicitacaoAssoalho.resistenciaFlexao.limiteCargaEquivalenteKN")
                .isNumber())
        .andExpect(
            jsonPath("$.casaAraucaria.solicitacoes.limitesCargaPilares[0].estado")
                .value("CALCULADO_COMPARAVEL"))
        .andExpect(
            jsonPath("$.casaAraucaria.solicitacoes.limitesCargaPilares[0].cargaSolicitanteKN")
                .isNumber())
        .andExpect(
            jsonPath("$.casaAraucaria.solicitacoes.limitesCargaPilares[0].limiteResistenteKN")
                .isNumber())
        .andExpect(jsonPath("$.consolidacaoMateriais.totais[0].unidade").value("un"))
        .andExpect(
            jsonPath("$.consolidacaoMateriais.totais[2].material").value("Baldrames de madeira"))
        .andExpect(
            jsonPath("$.consolidacaoMateriais.totais[5].material")
                .value("Tábuas de assoalho superior"))
        .andExpect(jsonPath("$.consolidacaoMateriais.totais[6].quantidade").value(16))
        .andExpect(jsonPath("$.avaliacaoConfiguracao.estado").value("CONFIGURACAO_COERENTE"))
        .andExpect(jsonPath("$.avaliacaoConfiguracao.impedimentos").isEmpty());
  }

  @Test
  void deveConverterCargasCompartilhadasEmParcelasLinearesNoContratoHttp() throws Exception {
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{"comprimento":8,"altura":3,"espessura":0.10,
					 "codigoMaterial":"TABUA_E_MATA_JUNTA",
					 "estruturaMadeira":{"larguraPilar":0.19,
					   "cargaPisoCompartilhadoPermanente":12,
					   "cargaPisoCompartilhadoVariavel":18}}
					"""))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.casaAraucaria.solicitacoes.frechais[0].parcelasCarga[0].valorLinear")
                .value(1.5))
        .andExpect(
            jsonPath("$.casaAraucaria.solicitacoes.frechais[0].parcelasCarga[1].valorLinear")
                .value(2.25));
  }

  @Test
  void deveRejeitarParcelaCompartilhadaIncompletaNoContratoHttp() throws Exception {
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{"comprimento":8,"altura":3,"espessura":0.10,
					 "codigoMaterial":"TABUA_E_MATA_JUNTA",
					 "estruturaMadeira":{"larguraPilar":0.19,
					   "cargaPisoCompartilhadoPermanente":12}}
					"""))
        .andExpect(status().isBadRequest());
  }

  @Test
  void deveRecusarMisturaImplicitaDeEstruturas() throws Exception {
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{"comprimento":4,"altura":3,"espessura":0.10,
					 "codigoMaterial":"TABUA_E_MATA_JUNTA",
					 "viga":{"largura":0.12},"estruturaMadeira":{"larguraPilar":0.19}}
					"""))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.mensagem")
                .value("A Casa de Araucária não pode ser combinada com estrutura de concreto"));
  }

  @Test
  void deveRecusarJanelaSobreEsteioIntermediario() throws Exception {
    mockMvc
        .perform(
            post("/api/analises-geometricas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
					{"comprimento":8,"altura":3,"espessura":0.10,
					 "codigoMaterial":"TABUA_E_MATA_JUNTA",
					 "aberturas":[{"tipo":"JANELA","largura":1,"altura":1,
					   "quantidade":1,"centroHorizontal":4,"distanciaPiso":1}],
					 "estruturaMadeira":{"larguraPilar":0.19}}
					"""))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.mensagem")
                .value(
                    "Uma abertura atravessa pilar ou junta do painel de madeira; reposicione o vão"));
  }
}
