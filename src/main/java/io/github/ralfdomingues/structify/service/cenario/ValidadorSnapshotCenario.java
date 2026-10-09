package io.github.ralfdomingues.structify.service.cenario;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ValidadorSnapshotCenario {
	private static final BigDecimal LIMITE_NUMERICO = new BigDecimal("1000000000");
	private static final BigDecimal TOLERANCIA_GEOMETRIA = new BigDecimal("0.000001");
	private static final Set<String> UNIDADES = Set.of("m", "cm", "mm");
	private static final Set<String> USOS = Set.of("RESIDENCIAL_GERAL", "SERVICO_LAVANDERIA", "VARANDA",
		"COBERTURA_MANUTENCAO", "PERSONALIZADO");
	private static final Map<String, Tipo> PAREDE = Map.ofEntries(
		Map.entry("comprimento", Tipo.NUMERO), Map.entry("altura", Tipo.NUMERO),
		Map.entry("espessura", Tipo.NUMERO), Map.entry("codigoMaterial", Tipo.MATERIAL),
		Map.entry("unidadeComprimento", Tipo.UNIDADE), Map.entry("unidadeAltura", Tipo.UNIDADE),
		Map.entry("unidadeEspessura", Tipo.UNIDADE), Map.entry("viga", Tipo.VIGA),
		Map.entry("pilar", Tipo.PILAR));
	private static final Map<String, Tipo> VIGA = Map.ofEntries(
		Map.entry("largura", Tipo.NUMERO), Map.entry("unidadeLargura", Tipo.UNIDADE),
		Map.entry("fck", Tipo.NUMERO), Map.entry("cargaLajePorArea", Tipo.NUMERO),
		Map.entry("comprimentoLaje", Tipo.NUMERO), Map.entry("unidadeComprimentoLaje", Tipo.UNIDADE),
		Map.entry("larguraLaje", Tipo.NUMERO), Map.entry("unidadeLarguraLaje", Tipo.UNIDADE),
		Map.entry("espessuraLaje", Tipo.NUMERO), Map.entry("unidadeEspessuraLaje", Tipo.UNIDADE),
		Map.entry("tipoUsoLaje", Tipo.USO), Map.entry("sobrecargaPersonalizadaLaje", Tipo.NUMERO),
		Map.entry("cargaAdicionalLinear", Tipo.NUMERO), Map.entry("naturezaCargaAdicional", Tipo.NATUREZA));
	private static final Map<String, Tipo> PILAR = Map.ofEntries(
		Map.entry("alturaLivre", Tipo.NUMERO), Map.entry("unidadeAlturaLivre", Tipo.UNIDADE),
		Map.entry("incluir", Tipo.BOOLEANO), Map.entry("menorDimensao", Tipo.NUMERO),
		Map.entry("unidadeMenorDimensao", Tipo.UNIDADE));
	private static final Map<String, Tipo> ABERTURA = Map.ofEntries(
		Map.entry("tipo", Tipo.ABERTURA), Map.entry("largura", Tipo.NUMERO),
		Map.entry("unidadeLargura", Tipo.UNIDADE), Map.entry("altura", Tipo.NUMERO),
		Map.entry("unidadeAltura", Tipo.UNIDADE), Map.entry("centroHorizontal", Tipo.NUMERO),
		Map.entry("distanciaPiso", Tipo.NUMERO), Map.entry("unidadeDistanciaPiso", Tipo.UNIDADE));

	public void validar(JsonNode snapshot) {
		if (snapshot == null || !snapshot.isObject() || !snapshot.path("schemaVersion").isIntegralNumber())
			throw invalido("Formato do snapshot incompatível");
		if (snapshot.path("schemaVersion").decimalValue().compareTo(BigDecimal.ONE) == 0) {
			validarParedeUnica(snapshot);
		} else if (snapshot.path("schemaVersion").decimalValue().compareTo(BigDecimal.valueOf(2)) == 0) {
			validarCasa(snapshot);
		} else if (snapshot.path("schemaVersion").decimalValue().compareTo(BigDecimal.valueOf(3)) == 0) {
			validarParedesLivres(snapshot);
		} else {
			throw invalido("Formato do snapshot incompatível");
		}
	}

	private void validarParedesLivres(JsonNode snapshot) {
		if (snapshot.size() != 4 || !snapshot.path("aberturas").isArray()
			|| !snapshot.path("paredesAdicionais").isArray()
			|| snapshot.path("paredesAdicionais").isEmpty()
			|| snapshot.path("paredesAdicionais").size() > 100)
			throw invalido("paredesAdicionais");
		validarConfiguracaoParede(snapshot, "");
		Set<Integer> ids = new HashSet<>();
		for (int indice = 0; indice < snapshot.path("paredesAdicionais").size(); indice++) {
			JsonNode parede = snapshot.path("paredesAdicionais").get(indice);
			String caminho = "paredesAdicionais[" + indice + "]";
			if (!parede.isObject() || (parede.size() != 10 && parede.size() != 12)
				|| !parede.path("id").isIntegralNumber()
				|| parede.path("id").intValue() <= 0 || !ids.add(parede.path("id").intValue())
				|| !Set.of("X", "Z").contains(parede.path("eixo").asText())
				|| !parede.path("sentido").isIntegralNumber()
				|| Math.abs(parede.path("sentido").intValue()) != 1)
				throw invalido(caminho);
			if (parede.size() == 12) validarConfiguracaoParede(parede, caminho + ".");
			for (String coordenada : Set.of("inicioX", "inicioZ", "fimX", "fimZ", "baseY", "altura", "espessura")) {
				JsonNode valor = parede.path(coordenada);
				if (!valor.isNumber() || valor.decimalValue().abs().compareTo(LIMITE_NUMERICO) > 0)
					throw invalido(caminho + "." + coordenada);
			}
			BigDecimal comprimento = parede.path("eixo").asText().equals("X")
				? parede.path("fimZ").decimalValue().subtract(parede.path("inicioZ").decimalValue()).abs()
				: parede.path("fimX").decimalValue().subtract(parede.path("inicioX").decimalValue()).abs();
			BigDecimal desvio = parede.path("eixo").asText().equals("X")
				? parede.path("fimX").decimalValue().subtract(parede.path("inicioX").decimalValue()).abs()
				: parede.path("fimZ").decimalValue().subtract(parede.path("inicioZ").decimalValue()).abs();
			if (comprimento.compareTo(BigDecimal.valueOf(0.5)) < 0
				|| desvio.compareTo(TOLERANCIA_GEOMETRIA) > 0
				|| parede.path("altura").decimalValue().signum() <= 0
				|| parede.path("espessura").decimalValue().compareTo(BigDecimal.valueOf(0.05)) < 0)
				throw invalido(caminho + ": geometria");
		}
	}

	private void validarParedeUnica(JsonNode snapshot) {
		if (snapshot.size() != 3 || !snapshot.path("aberturas").isArray())
			throw invalido("Formato do snapshot incompatível");
		validarConfiguracaoParede(snapshot, "");
	}

	private void validarCasa(JsonNode snapshot) {
		if (snapshot.size() != 3 || !snapshot.path("paredes").isArray()
			|| snapshot.path("paredes").size() != 4 || !snapshot.path("paredeAtivaId").isTextual())
			throw invalido("Formato do snapshot incompatível");
		Set<String> ids = new HashSet<>();
		Map<String, JsonNode> paredesPorId = new HashMap<>();
		for (int indice = 0; indice < 4; indice++) {
			JsonNode parede = snapshot.path("paredes").get(indice);
			String caminho = "paredes[" + indice + "]";
			if (!parede.isObject() || parede.size() != 6 || !parede.path("id").isTextual()
				|| parede.path("id").textValue().isBlank() || parede.path("id").textValue().length() > 64
				|| !ids.add(parede.path("id").textValue())) throw invalido(caminho + ".id");
			for (String coordenada : Set.of("origemX", "origemZ")) {
				JsonNode valor = parede.path(coordenada);
				if (!valor.isNumber() || valor.decimalValue().abs().compareTo(LIMITE_NUMERICO) > 0)
					throw invalido(caminho + "." + coordenada);
			}
			if (!parede.path("orientacao").isIntegralNumber()
				|| java.util.stream.IntStream.of(0, 90, 180, 270).noneMatch(angulo ->
					parede.path("orientacao").decimalValue().compareTo(BigDecimal.valueOf(angulo)) == 0))
				throw invalido(caminho + ".orientacao");
			validarConfiguracaoParede(parede, caminho + ".");
			paredesPorId.put(parede.path("id").textValue(), parede);
		}
		if (!ids.contains(snapshot.path("paredeAtivaId").textValue())) throw invalido("paredeAtivaId");
		validarRetangulo(paredesPorId);
	}

	private void validarRetangulo(Map<String, JsonNode> paredes) {
		JsonNode frente = paredes.get("frente");
		JsonNode direita = paredes.get("direita");
		JsonNode fundos = paredes.get("fundos");
		JsonNode esquerda = paredes.get("esquerda");
		if (frente == null || direita == null || fundos == null || esquerda == null
			|| frente.path("orientacao").intValue() != 0 || direita.path("orientacao").intValue() != 90
			|| fundos.path("orientacao").intValue() != 180 || esquerda.path("orientacao").intValue() != 270)
			throw invalido("paredes: contorno retangular");
		BigDecimal largura = comprimentoMetros(frente);
		BigDecimal profundidade = comprimentoMetros(direita);
		if (largura.signum() <= 0 || profundidade.signum() <= 0
			|| !igual(comprimentoMetros(fundos), largura) || !igual(comprimentoMetros(esquerda), profundidade)
			|| !posicao(frente, BigDecimal.ZERO, BigDecimal.ZERO)
			|| !posicao(direita, largura, BigDecimal.ZERO)
			|| !posicao(fundos, largura, profundidade)
			|| !posicao(esquerda, BigDecimal.ZERO, profundidade))
			throw invalido("paredes: contorno retangular");
	}

	private BigDecimal comprimentoMetros(JsonNode parede) {
		JsonNode valores = parede.path("valores");
		JsonNode comprimento = valores.path("comprimento");
		if (!comprimento.isNumber()) throw invalido("paredes: comprimento");
		BigDecimal divisor = switch (valores.path("unidadeComprimento").textValue()) {
			case "cm" -> BigDecimal.valueOf(100);
			case "mm" -> BigDecimal.valueOf(1000);
			default -> BigDecimal.ONE;
		};
		return comprimento.decimalValue().divide(divisor);
	}

	private boolean posicao(JsonNode parede, BigDecimal x, BigDecimal z) {
		return igual(parede.path("origemX").decimalValue(), x)
			&& igual(parede.path("origemZ").decimalValue(), z);
	}

	private boolean igual(BigDecimal primeiro, BigDecimal segundo) {
		return primeiro.subtract(segundo).abs().compareTo(TOLERANCIA_GEOMETRIA) <= 0;
	}

	private void validarConfiguracaoParede(JsonNode parede, String prefixo) {
		validarCampos(parede.path("valores"), PAREDE, prefixo + "valores");
		if (!parede.path("aberturas").isArray()) throw invalido(prefixo + "aberturas");
		for (int indice = 0; indice < parede.path("aberturas").size(); indice++)
			validarCampos(parede.path("aberturas").get(indice), ABERTURA,
				prefixo + "aberturas[" + indice + "]");
	}

	private void validarCampos(JsonNode objeto, Map<String, Tipo> campos, String caminho) {
		if (!objeto.isObject() || objeto.size() != campos.size()) throw invalido(caminho);
		for (var campo : campos.entrySet()) {
			JsonNode valor = objeto.get(campo.getKey());
			if (valor == null || !valido(valor, campo.getValue(), caminho + "." + campo.getKey()))
				throw invalido(caminho + "." + campo.getKey());
		}
	}

	private boolean valido(JsonNode valor, Tipo tipo, String caminho) {
		return switch (tipo) {
			case NUMERO -> valor.isNull() || valor.isNumber()
				&& valor.decimalValue().abs().compareTo(LIMITE_NUMERICO) <= 0;
			case UNIDADE -> valor.isTextual() && UNIDADES.contains(valor.textValue());
			case MATERIAL -> valor.isTextual() && (valor.textValue().isEmpty()
				|| Material.buscarPorCodigo(valor.textValue()).isPresent());
			case BOOLEANO -> valor.isBoolean();
			case USO -> valor.isNull() || valor.isTextual() && USOS.contains(valor.textValue());
			case NATUREZA -> valor.isNull() || valor.isTextual()
				&& Set.of("PERMANENTE", "VARIAVEL").contains(valor.textValue());
			case ABERTURA -> valor.isTextual() && Set.of("PORTA", "JANELA").contains(valor.textValue());
			case VIGA -> { validarCampos(valor, VIGA, caminho); yield true; }
			case PILAR -> { validarCampos(valor, PILAR, caminho); yield true; }
		};
	}

	private ResponseStatusException invalido(String caminho) {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST,
			"O snapshot do projeto é inválido em " + caminho);
	}

	private enum Tipo { NUMERO, UNIDADE, MATERIAL, BOOLEANO, USO, NATUREZA, ABERTURA, VIGA, PILAR }
}
