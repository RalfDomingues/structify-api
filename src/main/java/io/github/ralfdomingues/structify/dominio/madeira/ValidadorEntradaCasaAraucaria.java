package io.github.ralfdomingues.structify.dominio.madeira;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import java.math.BigDecimal;

/** Valida as dimensões e a forma de informar a carga do piso compartilhado. */
final class ValidadorEntradaCasaAraucaria {
	boolean validar(BigDecimal larguraPilar, boolean possuiPiso,
		BigDecimal cargaPermanente, BigDecimal cargaVariavel) {
		if (larguraPilar == null || larguraPilar.signum() <= 0) {
			throw new AnaliseGeometricaInvalidaException("Informe a largura inicial dos pilares de madeira");
		}
		boolean compartilhado = cargaPermanente != null || cargaVariavel != null;
		if (compartilhado && (possuiPiso || cargaPermanente == null || cargaVariavel == null
			|| cargaPermanente.signum() < 0 || cargaVariavel.signum() < 0)) {
			throw new AnaliseGeometricaInvalidaException("Informe as duas parcelas não negativas do piso compartilhado sem duplicar o piso individual");
		}
		return compartilhado;
	}
}
