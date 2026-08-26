package io.github.ralfdomingues.structify.dominio.pilar;

import java.math.BigDecimal;

public record ParcelaSolicitacaoPilar(
	String codigo,
	String descricao,
	BigDecimal valorCaracteristico,
	BigDecimal coeficientePonderacao,
	BigDecimal valorDeCalculo,
	String unidade
) {
}
