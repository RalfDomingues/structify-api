package io.github.ralfdomingues.structify.service.analisegeometrica;

import io.github.ralfdomingues.structify.dominio.estimativa.ParcelaMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.TotalMaterial;
import io.github.ralfdomingues.structify.dominio.estimativa.madeira.NomesComponentesMadeira;
import io.github.ralfdomingues.structify.dominio.madeira.InventarioEstruturaMadeira;
import io.github.ralfdomingues.structify.dominio.madeira.ResultadoCasaAraucaria;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Monta quantitativos em unidades inteiras para os componentes de madeira da Casa de Araucária. */
final class MontadorTotaisUnidadesMadeira {
  private final MontadorTotaisPisoMadeira montadorPiso = new MontadorTotaisPisoMadeira();

  List<TotalMaterial> montar(ResultadoCasaAraucaria casa) {
    List<TotalMaterial> totais = new ArrayList<>();
    adicionarTotalUnidades(
        totais,
        NomesComponentesMadeira.TABUAS_FECHAMENTO,
        casa.paineis().stream()
            .map(
                painel ->
                    new ParcelaMaterial(
                        "Painel " + painel.indice(),
                        BigDecimal.valueOf(painel.vedacao().quantidadeTabuas()),
                        "Tábuas de 30 cm equivalentes necessárias no painel, arredondadas para cima.",
                        painel.vedacao().fonte(),
                        "Sem reaproveitamento de cortes entre painéis."))
            .toList());
    adicionarTotalUnidades(
        totais,
        "Mata-juntas das faces interna e externa",
        casa.paineis().stream()
            .map(
                painel ->
                    new ParcelaMaterial(
                        "Painel " + painel.indice(),
                        BigDecimal.valueOf(painel.vedacao().quantidadeMataJuntas()),
                        "Trechos físicos de mata-junta do inventário, interrompidos pelas aberturas.",
                        painel.vedacao().fonte(),
                        "Cada trecho é contado como uma unidade; sem plano de reaproveitamento de cortes."))
            .toList());
    for (var tipo : InventarioEstruturaMadeira.TipoPeca.values()) {
      var pecas = casa.inventarioEstrutura().pecasDoTipo(tipo);
      if (pecas.isEmpty()) continue;
      String nome =
          switch (tipo) {
            case BALDRAME -> "Baldrames de madeira";
            case FRECHAL -> "Frechais de madeira";
            case PILAR -> "Esteios de madeira";
          };
      adicionarTotalUnidades(
          totais,
          nome,
          pecas.stream()
              .map(
                  peca ->
                      new ParcelaMaterial(
                          nome + " " + peca.indice(),
                          BigDecimal.ONE,
                          "Uma peça geométrica; comprimento "
                              + (tipo == InventarioEstruturaMadeira.TipoPeca.PILAR
                                  ? peca.altura()
                                  : peca.comprimento())
                              + " m.",
                          casa.fonte(),
                          "Peça geométrica sem emendas ou plano de corte comercial."))
              .toList());
    }
    totais.addAll(montadorPiso.montar(casa.pisoSuperior()));
    return List.copyOf(totais);
  }

  private void adicionarTotalUnidades(
      List<TotalMaterial> totais, String material, List<ParcelaMaterial> parcelas) {
    BigDecimal quantidade =
        parcelas.stream().map(ParcelaMaterial::quantidade).reduce(BigDecimal.ZERO, BigDecimal::add);
    totais.add(new TotalMaterial(material, "un", quantidade, List.copyOf(parcelas)));
  }
}
