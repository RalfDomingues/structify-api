package io.github.ralfdomingues.structify.dominio.regratecnica;

import java.math.BigDecimal;

public record ResultadoRegraTecnica(
	String codigoRegra,
	String nome,
	NivelResultadoRegra nivel,
	boolean aplicavel,
	String mensagem,
	BigDecimal valor,
	String unidade,
	String memoriaCalculo,
	String fonte,
	String limitacoes,
	String versao,
	String interpretacao,
	String motivoAplicabilidade,
	String referenciaAtualRelacionada
) {
}
