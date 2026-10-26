package io.github.ralfdomingues.structify.dominio.estimativa.consolidacao;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.ElementoVao;
import io.github.ralfdomingues.structify.dominio.distribuicaoestrutural.ResultadoDistribuicaoEstrutural;
import io.github.ralfdomingues.structify.dominio.estimativa.ConsolidacaoMateriais;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaComponente;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.ParcelaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.VolumeGeometricoSemComposicao;
import io.github.ralfdomingues.structify.dominio.viga.EntradaViga;
import java.util.List;

/** Soma apenas parcelas da mesma grandeza e unidade, preservando a origem de cada consumo. */
public class ConsolidadorMateriais {
	private final CalculadorVolumesGeometricosSemComposicao calculadorVolumes = new CalculadorVolumesGeometricosSemComposicao();
	private final AdicionadorMateriaisVao adicionadorMateriaisVao = new AdicionadorMateriaisVao();
	private final AdicionadorConcretoEstrutural adicionadorConcreto = new AdicionadorConcretoEstrutural();

	public ConsolidacaoMateriais consolidar(EstimativaMaterial estimativa, List<ElementoVao> elementosVao,
		ResultadoDistribuicaoEstrutural distribuicao, EntradaViga entradaViga) {
		AcumuladorParcelasMateriais acumuladorParcelas = new AcumuladorParcelasMateriais();
		for (EstimativaComponente componente : estimativa.componentes()) {
			acumuladorParcelas.adicionarComponente(componente, estimativa.memoriaCalculo());
		}
		adicionadorMateriaisVao.adicionar(elementosVao, acumuladorParcelas);
		List<VolumeGeometricoSemComposicao> volumes = calculadorVolumes.calcular(distribuicao, entradaViga);
		boolean composicaoC25 = adicionadorConcreto.adicionar(volumes, entradaViga, acumuladorParcelas);
		return acumuladorParcelas.consolidar(volumes, composicaoC25);
	}

}
