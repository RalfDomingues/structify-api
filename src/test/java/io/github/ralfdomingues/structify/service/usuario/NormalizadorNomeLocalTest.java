package io.github.ralfdomingues.structify.service.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class NormalizadorNomeLocalTest {
  @Test
  void alinhaWhitespaceUnicodeNasExtremidadesAoTrimDaInterface() {
    assertThat(NormalizadorNomeLocal.normalizar("\u00A0\u2003Ana\uFEFF", 80, "nome inválido"))
        .isEqualTo("Ana");
    assertThat(NormalizadorNomeLocal.normalizar("  Ana  ", 80, "nome inválido")).isEqualTo("Ana");
    assertThat(NormalizadorNomeLocal.normalizar("\u001CAna\u001C", 80, "nome inválido"))
        .isEqualTo("\u001CAna\u001C");
  }

  @Test
  void rejeitaNomeQueContemSomenteWhitespaceUnicode() {
    assertThatThrownBy(
            () -> NormalizadorNomeLocal.normalizar("\u00A0\u2003\uFEFF", 80, "nome inválido"))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("nome inválido");
  }
}
