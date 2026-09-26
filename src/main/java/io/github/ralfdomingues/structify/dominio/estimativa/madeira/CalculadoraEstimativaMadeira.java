package io.github.ralfdomingues.structify.dominio.estimativa.madeira;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Abertura;
import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;
import java.util.List;

/** Aplica a composição fixa de tábuas e mata-juntas e seus avisos de espessura. */
public final class CalculadoraEstimativaMadeira {
	private final ComposicaoMadeiraTradicional composicao = new ComposicaoMadeiraTradicional();

	public EstimativaMaterial estimar(Parede parede, List<Abertura> aberturas, Material material) {
		return incluirAvisoEspessura(parede, material, composicao.estimar(parede, aberturas, material));
	}

	public EstimativaMaterial estimar(Parede parede, Material material,
		InventarioVedacaoMadeira.Resultado inventario, String complementoMemoria) {
		return incluirAvisoEspessura(parede, material,
			composicao.estimar(parede, material, inventario, complementoMemoria));
	}

	private EstimativaMaterial incluirAvisoEspessura(Parede parede, Material material,
		EstimativaMaterial estimativa) {
		if (parede.espessura().compareTo(material.espessuraNominalMetros()) == 0) return estimativa;
		return new EstimativaMaterial(
			estimativa.codigoMaterial(), estimativa.nomeMaterial(), estimativa.quantidade(), estimativa.unidade(),
			estimativa.percentualPerda(), estimativa.memoriaCalculo(), estimativa.componentes(), true, "",
			"A espessura informada altera o volume geométrico, mas não redimensiona a composição fixa de madeira. " +
			"Os quantitativos continuam baseados na vedação nominal de " +
			material.espessuraNominalMetros().multiply(new BigDecimal("100")).stripTrailingZeros().toPlainString() + " cm.");
	}
}
