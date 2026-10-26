package io.github.ralfdomingues.structify.api.analisegeometrica;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.util.List;

public record AnaliseGeometricaRequest(
	@NotNull(message = "comprimento é obrigatório")
	@Positive(message = "comprimento deve ser maior que zero")
	BigDecimal comprimento,

	@NotNull(message = "altura é obrigatória")
	@Positive(message = "altura deve ser maior que zero")
	BigDecimal altura,

	@NotNull(message = "espessura é obrigatória")
	@Positive(message = "espessura deve ser maior que zero")
	BigDecimal espessura,

	@NotBlank(message = "material é obrigatório")
	String codigoMaterial,

	List<@jakarta.validation.Valid AberturaRequest> aberturas,

	@jakarta.validation.Valid
	VigaRequest viga,

	@jakarta.validation.Valid
	PilarRequest pilar,
	@jakarta.validation.Valid EstruturaMadeiraRequest estruturaMadeira,
	List<@NotNull @Positive BigDecimal> posicoesApoiosIntermediarios
) {

	public List<AberturaRequest> aberturasNormalizadas() {
		if (aberturas == null) {
			return List.of();
		}

		return aberturas;
	}
}
