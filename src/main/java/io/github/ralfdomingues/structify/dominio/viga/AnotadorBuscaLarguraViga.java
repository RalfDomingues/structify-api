package io.github.ralfdomingues.structify.dominio.viga;

/** Acrescenta ao resultado as condições e limitações da busca automática de largura. */
final class AnotadorBuscaLarguraViga {
  ResultadoViga anotar(ResultadoViga resultado) {
    boolean secaoAtende =
        resultado.resistenciaFlexao() != null && resultado.resistenciaFlexao().secaoAtende();
    String memoria =
        resultado.memoriaCalculo()
            + (secaoAtende
                ? ". A largura foi selecionada automaticamente como a menor seção, a partir de 12 cm com resolução de 1 cm, "
                    + "cuja resistência preliminar à flexão atende ao momento solicitante."
                : ". A busca automática não encontrou, até 2,00 m, uma seção cuja resistência preliminar à flexão atenda "
                    + "ao momento solicitante; é exibida a maior seção avaliada para comparação.");
    String limitacoes =
        resultado.limitacoes()
            + " A busca automática avalia larguras até 2,00 m; se a seção máxima não atende, "
            + "o resultado mantém a comparação desfavorável. A largura é pré-dimensionada somente pela flexão simples do perfil existente; "
            + "não verifica cisalhamento, ligações, flecha, fissuração ou estabilidade global.";
    return new ResultadoViga(
        resultado.codigoRegraGeometrica(),
        resultado.codigoRegraCarga(),
        resultado.vao(),
        resultado.largura(),
        resultado.alturaEstimadaSemArredondamento(),
        resultado.alturaAdotada(),
        resultado.fck(),
        resultado.parcelasCarga(),
        resultado.cargaCaracteristicaTotal(),
        resultado.momentoFletorCaracteristicoMaximo(),
        resultado.cortanteCaracteristicoMaximo(),
        resultado.reacaoApoioA(),
        resultado.reacaoApoioB(),
        resultado.avisoCargaLaje(),
        resultado.estadoVerificacaoEstrutural(),
        memoria,
        resultado.fonte(),
        limitacoes,
        resultado.resistenciaFlexao(),
        resultado.limiteCargaLaje());
  }
}
