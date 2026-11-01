package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.Parede;
import io.github.ralfdomingues.structify.dominio.estimativa.EstimativaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.CalculadoraEstimativaMadeira;
import io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria;
import io.github.ralfdomingues.structify.dominio.material.Material;
import java.math.BigDecimal;

/** Reconstroi a estimativa do fechamento com as quantidades inteiras calculadas por painel. */
final class ReconciliadorInventarioVedacaoMadeira {
  private static final String MEMORIA =
      "Fechamento recortado nas faces dos esteios de madeira; peças estruturais têm inventário separado.";
  private final CalculadoraEstimativaMadeira calculadora = new CalculadoraEstimativaMadeira();
  private final AgregadorInventarioVedacaoPaineis agregadorInventario =
      new AgregadorInventarioVedacaoPaineis();
  private final ReconciliadorComponentesVedacao reconciliadorComponentes =
      new ReconciliadorComponentesVedacao();

  EstimativaMaterial reconciliar(Parede parede, ResultadoCasaAraucaria casa) {
    var inventario = agregadorInventario.agregar(casa);
    var estimativa = calculadora.estimar(parede, Material.TABUA_E_MATA_JUNTA, inventario, MEMORIA);
    BigDecimal totalTabuas =
        casa.paineis().stream()
            .map(painel -> BigDecimal.valueOf(painel.vedacao().quantidadeTabuas()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal totalMataJuntas =
        casa.paineis().stream()
            .map(painel -> BigDecimal.valueOf(painel.vedacao().quantidadeMataJuntas()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    var componentes =
        reconciliadorComponentes.reconciliar(
            estimativa.componentes(), totalTabuas, totalMataJuntas);
    return new EstimativaMaterial(
        estimativa.codigoMaterial(),
        estimativa.nomeMaterial(),
        totalTabuas,
        estimativa.unidade(),
        estimativa.percentualPerda(),
        estimativa.memoriaCalculo(),
        componentes,
        estimativa.aplicavel(),
        estimativa.motivoNaoAplicabilidade(),
        estimativa.aviso());
  }
}
