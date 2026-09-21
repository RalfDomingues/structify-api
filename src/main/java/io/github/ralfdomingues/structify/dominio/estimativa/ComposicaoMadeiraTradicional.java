package io.github.ralfdomingues.structify.dominio.estimativa;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Vedacao da Casa de Araucaria: estrutura e piso possuem inventarios separados. */
public class ComposicaoMadeiraTradicional {
	private static final BigDecimal MODULO_TABUA = new BigDecimal("0.30");
	private static final InventarioVedacaoMadeira.Parametros PARAMETROS =
		new InventarioVedacaoMadeira.Parametros(MODULO_TABUA, new BigDecimal("0.025"),
			new BigDecimal("0.06"), new BigDecimal("0.012"));
	private static final String FONTE = "Szucs e Batista (2007), Casa de Araucaria, p. 800; "
		+ "Batista (2007), sec. 3.5.2-3.5.5. Secao da mata-junta de 6 x 1,2 cm "
		+ "adotada provisoriamente da variante de Zani (2013), pendente de confirmacao para Curitiba.";

	public static InventarioVedacaoMadeira.Parametros parametros() {
		return PARAMETROS;
	}

	public EstimativaMaterial estimar(Parede parede, List<Abertura> aberturas, Material material) {
		var inventario = InventarioVedacaoMadeira.calcular(parede, aberturas, PARAMETROS);
		return estimar(parede, material, inventario, "");
	}

	public EstimativaMaterial estimar(Parede parede, Material material,
		InventarioVedacaoMadeira.Resultado inventario, String complementoMemoria) {
		BigDecimal tabuasEquivalentes = inventario.areaTabuas()
			.divide(MODULO_TABUA.multiply(parede.altura()), 8, RoundingMode.HALF_UP)
			.setScale(0, RoundingMode.CEILING);
		BigDecimal mataJuntasEquivalentes = inventario.metrosMataJuntas()
			.divide(parede.altura(), 0, RoundingMode.CEILING);
		return new EstimativaMaterial(material.codigo(), material.nome(),
			inventario.areaTabuas().setScale(4, RoundingMode.HALF_UP), "m²", material.percentualPerda(),
			"Fechamento de uma camada de tabuas verticais e mata-juntas nas duas faces. " + FONTE
				+ " Pilares, vigas e piso superior nao fazem parte do quantitativo da vedacao."
				+ (complementoMemoria == null || complementoMemoria.isBlank() ? "" : " " + complementoMemoria),
			List.of(
				new EstimativaComponente("Tábuas verticais de fechamento",
					inventario.areaTabuas().setScale(4, RoundingMode.HALF_UP), "m²",
					"Área líquida; espessura nominal 2,5 cm; volume instalado "
						+ inventario.volumeTabuas().toPlainString() + " m³. " + FONTE,
					"NENHUMA_PERDA_CONSIDERADA", null, "Não se aplica", "Sem reserva de compra"),
				new EstimativaComponente("Tábuas equivalentes de 30 cm", tabuasEquivalentes, "un",
					"Área líquida / (0,30 m × altura), arredondada para cima; equivalência comercial, não peças posicionadas.",
					"NENHUMA_PERDA_CONSIDERADA", null, "Não se aplica", "Sem reserva de compra"),
				new EstimativaComponente("Mata-juntas nas duas faces", mataJuntasEquivalentes, "un",
					inventario.metrosMataJuntas().toPlainString() + " m instalados / "
						+ parede.altura().toPlainString() + " m de referência; volume "
						+ inventario.volumeMataJuntas().toPlainString() + " m³. " + FONTE,
					"NENHUMA_PERDA_CONSIDERADA", null, "Não se aplica", "Sem reserva de compra")
			));
	}
}
