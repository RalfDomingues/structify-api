package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.ResultadoAnaliseGeometrica;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;

@Service
public class AnaliseGeometricaService {

	public ResultadoAnaliseGeometrica analisar(
		BigDecimal comprimento,
		BigDecimal altura,
		BigDecimal espessura
	) {
		Parede parede = new Parede(comprimento, altura, espessura);

		return new ResultadoAnaliseGeometrica(
			parede.calcularArea(),
			parede.calcularVolume()
		);
	}
}
