package io.github.ralfdomingues.structify.dominio.estimativa.madeira;

import io.github.ralfdomingues.structify.dominio.estimativa.*;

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
		BigDecimal mataJuntasEquivalentes = BigDecimal.valueOf(inventario.quantidadeMataJuntas());
		return new EstimativaMaterial(material.codigo(), material.nome(),
			tabuasEquivalentes, "un", material.percentualPerda(),
			"Fechamento de uma camada de tabuas verticais, com mata-juntas nas faces interna e externa. " + FONTE
				+ " Espessura geométrica informada para a envoltória da parede: "
				+ parede.espessura().multiply(new BigDecimal("100")).stripTrailingZeros().toPlainString()
				+ " cm. As quantidades, os volumes de madeira instalada e o peso próprio usam as seções "
				+ "das tábuas (2,5 cm) e mata-juntas (1,2 cm) do perfil, independentemente da profundidade da envoltória."
				+ " Pilares, vigas e piso superior nao fazem parte do quantitativo da vedacao."
				+ (complementoMemoria == null || complementoMemoria.isBlank() ? "" : " " + complementoMemoria),
			List.of(
				new EstimativaComponente(NomesComponentesMadeira.TABUAS_FECHAMENTO,
					tabuasEquivalentes, "un",
					"Área líquida / (0,30 m × altura), arredondada para cima; espessura nominal 2,5 cm; volume instalado "
						+ inventario.volumeTabuas().toPlainString() + " m³. " + FONTE,
					"NENHUMA_PERDA_CONSIDERADA", null, "Não se aplica", "Sem reserva de compra"),
				new EstimativaComponente(NomesComponentesMadeira.MATA_JUNTAS_DUAS_FACES, mataJuntasEquivalentes, "un",
					inventario.quantidadeMataJuntas() + " trechos físicos do inventário; "
						+ inventario.metrosMataJuntas().toPlainString() + " m instalados; volume "
						+ inventario.volumeMataJuntas().toPlainString() + " m³. " + FONTE,
					"NENHUMA_PERDA_CONSIDERADA", null, "Não se aplica", "Sem reserva de compra")
			));
	}
}
