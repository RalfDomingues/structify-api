package io.github.ralfdomingues.structify.api.analisegeometrica;

import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ralfdomingues.structify.api.error.GlobalExceptionHandler;
import io.github.ralfdomingues.structify.service.analisegeometrica.AnaliseGeometricaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

class MatrizCombinacoesEstruturaisHttpTest {

	private MockMvc mockMvc;

	@BeforeEach
	void configurarApiRealSemInfraestruturaExterna() {
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders
			.standaloneSetup(new AnaliseGeometricaController(new AnaliseGeometricaService()))
			.setControllerAdvice(new GlobalExceptionHandler())
			.setValidator(validator)
			.build();
	}

	@Test
	void deveResponderParedeSemLajeVigaOuPilar() throws Exception {
		mockMvc.perform(requisicao(corpoSemElementos()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.distribuicaoEstrutural.quantidadePaineis").value(1))
			.andExpect(jsonPath("$.distribuicaoEstrutural.quantidadePilares").value(0))
			.andExpect(jsonPath("$.distribuicaoEstrutural.pilares", hasSize(0)))
			.andExpect(jsonPath("$.avaliacaoConfiguracao.ressalvas",
				hasItems("A análise não inclui vigas e pilares pré-dimensionados.")));
	}

	@Test
	void deveAceitarApoiosIntermediariosExplicitosNoContratoHttp() throws Exception {
		mockMvc.perform(requisicao("""
			{"comprimento":6,"altura":2.8,"espessura":0.09,"codigoMaterial":"BLOCO_CERAMICO",
			 "aberturas":[],"viga":{"largura":0.3,"fck":25,"cargaLajePorArea":5,
			 "areaInfluenciaLaje":4.5,"vaoLaje":3,"espessuraLaje":0.15,"tipoUsoLaje":"RESIDENCIAL_GERAL"},
			 "pilar":{"alturaLivre":2.8,"menorDimensao":0.25},
			 "posicoesApoiosIntermediarios":[3]}
			"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.distribuicaoEstrutural.quantidadePaineis").value(2))
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].comprimento").value(3.0))
			.andExpect(jsonPath("$.distribuicaoEstrutural.pilares", hasSize(3)));
	}

	@Test
	void deveRejeitarPilarSemLajeOuViga() throws Exception {
		mockMvc.perform(requisicao(corpo(false, false, true)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.mensagem").value("O pilar exige os dados completos da viga"));
	}

	@Test
	void deveResponderVigaSemLajeOuPilar() throws Exception {
		mockMvc.perform(requisicao(corpo(false, true, false)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis", hasSize(1)))
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].comprimento").value(8.0))
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[*].resultadoViga", hasSize(1)))
			.andExpect(jsonPath("$.distribuicaoEstrutural.pilares", hasSize(0)))
			.andExpect(jsonPath("$.avaliacaoConfiguracao.ressalvas",
				hasItems("A viga foi calculada como um único trecho preliminar, mas não possui pilares configurados para materializar seus apoios.")));
	}

	@Test
	void deveDimensionarVigaAutomaticamenteQuandoLajeNaoInformaLargura() throws Exception {
		mockMvc.perform(requisicao(corpo(true, false, false)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.largura",
				org.hamcrest.Matchers.greaterThanOrEqualTo(0.12)))
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.resistenciaFlexao.secaoAtende")
				.value(true))
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.memoriaCalculo",
				org.hamcrest.Matchers.containsString("selecionada automaticamente")))
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.parcelasCarga[*].codigo",
				hasItems("LAJE_PERMANENTE_ADICIONAL", "LAJE_SOBRECARGA")));
	}

	@Test
	void deveDimensionarVigaAutomaticamenteQuandoLajeEPilarNaoInformamLargura() throws Exception {
		mockMvc.perform(requisicao(corpo(true, false, true)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.largura",
				org.hamcrest.Matchers.greaterThanOrEqualTo(0.12)))
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.resistenciaFlexao.secaoAtende")
				.value(true))
			.andExpect(jsonPath("$.distribuicaoEstrutural.pilares", hasSize(3)))
			.andExpect(jsonPath("$.distribuicaoEstrutural.pilares[0].resultadoPilar.codigoRegra")
				.value("PILAR-GEO-001"));
	}

	@Test
	void deveResponderLajeEVigaSemPilar() throws Exception {
		mockMvc.perform(requisicao(corpo(true, true, false)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.parcelasCarga[*].codigo",
				hasItems("LAJE_PERMANENTE_ADICIONAL", "LAJE_SOBRECARGA")))
			.andExpect(jsonPath("$.distribuicaoEstrutural.pilares", hasSize(0)))
			.andExpect(jsonPath("$.avaliacaoConfiguracao.ressalvas",
				hasItems("A viga foi calculada como um único trecho preliminar, mas não possui pilares configurados para materializar seus apoios.")));
	}

	@Test
	void deveResponderVigaEPilarSemLaje() throws Exception {
		mockMvc.perform(requisicao(corpo(false, true, true)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.parcelasCarga[*].codigo",
				hasItems("PESO_PROPRIO_VIGA", "PAREDE")))
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.resistenciaFlexao.estado")
				.value("CALCULADO_COMPARAVEL"))
			.andExpect(jsonPath("$.distribuicaoEstrutural.pilares[*].resultadoPilar", hasSize(3)))
			.andExpect(jsonPath("$.avaliacaoConfiguracao.impedimentos", hasSize(0)));
	}

	@Test
	void deveAceitarDimensaoOmitidaDoPilarEExporPadraoNaCena() throws Exception {
		mockMvc.perform(requisicao("""
			{"comprimento":8,"altura":3,"espessura":0.09,"codigoMaterial":"BLOCO_CERAMICO",
			 "viga":{"largura":0.12,"fck":25},"pilar":{"alturaLivre":3}}
			"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.distribuicaoEstrutural.pilares", hasSize(3)))
			.andExpect(jsonPath("$.distribuicaoEstrutural.pilares[0].dimensaoLongitudinal").value(0.19))
			.andExpect(jsonPath("$.distribuicaoEstrutural.pilares[1].resultadoPilar.menorDimensao").value(0.19));
	}

	@Test
	void deveResponderLajeVigaEPilar() throws Exception {
		mockMvc.perform(requisicao(corpo(true, true, true)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.parcelasCarga[*].codigo",
				hasItems("LAJE_PERMANENTE_ADICIONAL", "LAJE_SOBRECARGA")))
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[*].resultadoViga", hasSize(2)))
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.limiteCargaLaje.estado").value("CALCULADO_COMPARAVEL"))
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.limiteCargaLaje.cargaSolicitanteKN").isNumber())
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.limiteCargaLaje.limiteResistenteKN").isNumber())
			.andExpect(jsonPath("$.distribuicaoEstrutural.pilares[*].resultadoPilar", hasSize(3)))
			.andExpect(jsonPath("$.distribuicaoEstrutural.pilares[0].resultadoPilar.limiteCarga.estado").value("CALCULADO_COMPARAVEL"))
			.andExpect(jsonPath("$.distribuicaoEstrutural.pilares[0].resultadoPilar.limiteCarga.cargaSolicitanteKN").isNumber())
			.andExpect(jsonPath("$.distribuicaoEstrutural.pilares[0].resultadoPilar.limiteCarga.limiteResistenteKN").isNumber())
			.andExpect(jsonPath("$.avaliacaoConfiguracao.titulo").value("Verificação com erros"))
			.andExpect(jsonPath("$.avaliacaoConfiguracao.impedimentos", hasSize(2)))
			.andExpect(jsonPath("$.avaliacaoConfiguracao.impedimentos[*]", hasItems(
				org.hamcrest.Matchers.containsString("não atende:"))));
	}

	@Test
	void deveUsarLarguraAutomaticaEConcretoPadraoQuandoObjetoDeVigaVazio() throws Exception {
		mockMvc.perform(requisicao(
			"{\"comprimento\":8,\"altura\":2.8,\"espessura\":0.09,\"codigoMaterial\":\"BLOCO_CERAMICO\",\"viga\":{}}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.largura",
				org.hamcrest.Matchers.greaterThanOrEqualTo(0.12)))
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.resistenciaFlexao.secaoAtende")
				.value(true))
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.fck").value(25))
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.memoriaCalculo",
				org.hamcrest.Matchers.containsString("selecionada automaticamente")));
	}

	@Test
	void deveAdotarC25ParaVigaSemClasseInformada() throws Exception {
		mockMvc.perform(requisicao(
			"{\"comprimento\":8,\"altura\":2.8,\"espessura\":0.09,\"codigoMaterial\":\"BLOCO_CERAMICO\",\"viga\":{\"largura\":0.12}}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.distribuicaoEstrutural.paineis[0].resultadoViga.fck").value(25));
	}

	@Test
	void deveExporElementosLocaisComRastreabilidadeNoContratoReal() throws Exception {
		mockMvc.perform(requisicao("""
			{"comprimento":8,"altura":3,"espessura":0.09,"codigoMaterial":"BLOCO_CERAMICO",
			 "aberturas":[{"tipo":"JANELA","largura":1.2,"altura":1,"quantidade":1,"centroHorizontal":2,"distanciaPiso":0.9}]}
			"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.elementosVao", hasSize(2)))
			.andExpect(jsonPath("$.elementosVao[*].tipoElemento", hasItems("VERGA", "CONTRAVERGA")))
			.andExpect(jsonPath("$.elementosVao[0].estadoVerificacaoEstrutural").value("NAO_VERIFICADO"))
			.andExpect(jsonPath("$.elementosVao[0].fonte").exists())
			.andExpect(jsonPath("$.elementosVao[0].memoriaCalculo").exists())
			.andExpect(jsonPath("$.elementosVao[0].solicitacao.codigoRegra").value("VERGA-SOL-001"))
			.andExpect(jsonPath("$.elementosVao[0].solicitacao.aplicavel").value(true))
			.andExpect(jsonPath("$.elementosVao[0].solicitacao.limiteCarga.estado").value("CALCULADO_COMPARAVEL"))
			.andExpect(jsonPath("$.elementosVao[0].solicitacao.limiteCarga.cargaSolicitanteKN").isNumber())
			.andExpect(jsonPath("$.elementosVao[0].solicitacao.limiteCarga.limiteResistenteKN").isNumber())
			.andExpect(jsonPath("$.elementosVao[1].solicitacao.codigoRegra").value("CONTRAVERGA-SOL-001"))
			.andExpect(jsonPath("$.elementosVao[1].solicitacao.limiteCarga.estado").value("CALCULADO_COMPARAVEL"))
			.andExpect(jsonPath("$.elementosVao[1].solicitacao.limiteCarga.cargaSolicitanteKN").isNumber())
			.andExpect(jsonPath("$.elementosVao[1].solicitacao.limiteCarga.limiteResistenteKN").isNumber())
			.andExpect(jsonPath("$.elementosVao[1].solicitacao.limiteCarga.limitacoes")
				.value(org.hamcrest.Matchers.containsString("vão livre")))
			.andExpect(jsonPath("$.elementosVao[1].solicitacao.pesoPorArea").value(2.5))
			.andExpect(jsonPath("$.consolidacaoMateriais.totais[2].material").value("Peça pré-moldada de concreto armado"))
			.andExpect(jsonPath("$.consolidacaoMateriais.totais[2].quantidade").value(34))
			.andExpect(jsonPath("$.consolidacaoMateriais.totais[2].unidade").value("L"))
			.andExpect(jsonPath("$.consolidacaoMateriais.totais[2].parcelas", hasSize(2)))
			.andExpect(jsonPath("$.consolidacaoMateriais.totais[3].quantidade").value(4.42));
	}

	@Test
	void deveConterUltimoPilarInteiramenteNoFimDaParedeLonga() throws Exception {
		mockMvc.perform(requisicao("""
			{"comprimento":80,"altura":3,"espessura":0.09,"codigoMaterial":"BLOCO_CERAMICO",
			 "viga":{"largura":0.12,"fck":25},
			 "pilar":{"alturaLivre":3,"posicao":"EXTREMIDADE","menorDimensao":0.19}}
			"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.distribuicaoEstrutural.quantidadePaineis").value(18))
			.andExpect(jsonPath("$.distribuicaoEstrutural.quantidadePilares").value(19))
			.andExpect(jsonPath("$.distribuicaoEstrutural.pilares[18].posicaoLongitudinal").value(79.905))
			.andExpect(jsonPath("$.distribuicaoEstrutural.pilares[18].inicioHorizontal").value(79.81))
			.andExpect(jsonPath("$.distribuicaoEstrutural.pilares[18].fimHorizontal").value(80.0));
	}

	private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder requisicao(String conteudo) {
		return post("/api/analises-geometricas").contentType(MediaType.APPLICATION_JSON).content(conteudo);
	}

	private String corpoSemElementos() {
		return corpo(false, false, false);
	}

	private String corpo(boolean possuiLaje, boolean possuiViga, boolean possuiPilar) {
		String viga = "";
		if (possuiLaje || possuiViga) {
			String dadosViga = possuiViga ? "\"largura\":0.12,\"fck\":25" : "";
			String dadosLaje = possuiLaje
				? (dadosViga.isEmpty() ? "" : ",")
					+ "\"cargaLajePorArea\":4,\"areaInfluenciaLaje\":8,\"espessuraLaje\":0.12,\"tipoUsoLaje\":\"RESIDENCIAL_GERAL\""
				: "";
			viga = ",\"viga\":{" + dadosViga + dadosLaje + "}";
		}
		String pilar = possuiPilar
			? ",\"pilar\":{\"alturaLivre\":2.8,\"posicao\":\"EXTREMIDADE\",\"menorDimensao\":0.19}"
			: "";
		return "{\"comprimento\":8,\"altura\":2.8,\"espessura\":0.09,"
			+ "\"codigoMaterial\":\"BLOCO_CERAMICO\"" + viga + pilar + "}";
	}
}
