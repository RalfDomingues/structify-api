package io.github.ralfdomingues.structify.dominio.avaliacao;

import java.util.List;

public record AvaliacaoConfiguracao(
    EstadoAvaliacao estado,
    String titulo,
    String resumo,
    List<String> impedimentos,
    List<String> ressalvas,
    List<String> criteriosAtendidos) {}
