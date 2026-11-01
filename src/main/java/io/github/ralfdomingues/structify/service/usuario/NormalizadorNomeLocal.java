package io.github.ralfdomingues.structify.service.usuario;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Aplica o trimming e o limite de caracteres dos nomes locais. */
public final class NormalizadorNomeLocal {
  private NormalizadorNomeLocal() {}

  public static String normalizar(String nome, int limite, String mensagemErro) {
    if (nome == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensagemErro);
    }
    String normalizado = removerWhitespaceUnicodeNasExtremidades(nome);
    if (normalizado.isEmpty() || normalizado.length() > limite) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensagemErro);
    }
    return normalizado;
  }

  private static String removerWhitespaceUnicodeNasExtremidades(String valor) {
    int inicio = 0;
    int fim = valor.length();
    while (inicio < fim) {
      int codigo = valor.codePointAt(inicio);
      if (!ehWhitespaceJavaScript(codigo)) break;
      inicio += Character.charCount(codigo);
    }
    while (inicio < fim) {
      int codigo = valor.codePointBefore(fim);
      if (!ehWhitespaceJavaScript(codigo)) break;
      fim -= Character.charCount(codigo);
    }
    return valor.substring(inicio, fim);
  }

  private static boolean ehWhitespaceJavaScript(int codigo) {
    return codigo >= 0x0009 && codigo <= 0x000D
        || codigo == 0x0020
        || codigo == 0x00A0
        || codigo == 0x1680
        || codigo >= 0x2000 && codigo <= 0x200A
        || codigo == 0x2028
        || codigo == 0x2029
        || codigo == 0x202F
        || codigo == 0x205F
        || codigo == 0x3000
        || codigo == 0xFEFF;
  }
}
