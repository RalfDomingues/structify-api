package io.github.ralfdomingues.structify.api.error;

import java.util.List;

public record RespostaErroApi(
    int status, String erro, String mensagem, List<ErroCampoResponse> campos) {}
