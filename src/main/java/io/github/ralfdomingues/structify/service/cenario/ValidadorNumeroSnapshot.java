package io.github.ralfdomingues.structify.service.cenario;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;

/** Aplica o limite comum aos valores numéricos serializados nos snapshots. */
final class ValidadorNumeroSnapshot {
	private static final BigDecimal LIMITE = new BigDecimal("1000000000");

	private ValidadorNumeroSnapshot() { }

	static boolean dentroDoLimite(JsonNode valor) {
		return valor.isNumber() && valor.decimalValue().abs().compareTo(LIMITE) <= 0;
	}
}
