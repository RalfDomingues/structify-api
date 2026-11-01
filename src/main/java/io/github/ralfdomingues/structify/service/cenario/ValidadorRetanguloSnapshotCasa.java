package io.github.ralfdomingues.structify.service.cenario;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.web.server.ResponseStatusException;

/** Verifica lados, dimensões e coordenadas do contorno retangular persistido. */
final class ValidadorRetanguloSnapshotCasa {
  private static final BigDecimal TOLERANCIA_GEOMETRIA = new BigDecimal("0.000001");

  void validar(Map<String, JsonNode> paredes) {
    JsonNode frente = paredes.get("frente");
    JsonNode direita = paredes.get("direita");
    JsonNode fundos = paredes.get("fundos");
    JsonNode esquerda = paredes.get("esquerda");
    if (frente == null
        || direita == null
        || fundos == null
        || esquerda == null
        || frente.path("orientacao").intValue() != 0
        || direita.path("orientacao").intValue() != 90
        || fundos.path("orientacao").intValue() != 180
        || esquerda.path("orientacao").intValue() != 270)
      throw invalido("paredes: contorno retangular");
    BigDecimal largura = comprimentoMetros(frente);
    BigDecimal profundidade = comprimentoMetros(direita);
    if (largura.signum() <= 0
        || profundidade.signum() <= 0
        || !igual(comprimentoMetros(fundos), largura)
        || !igual(comprimentoMetros(esquerda), profundidade)
        || !posicao(frente, BigDecimal.ZERO, BigDecimal.ZERO)
        || !posicao(direita, largura, BigDecimal.ZERO)
        || !posicao(fundos, largura, profundidade)
        || !posicao(esquerda, BigDecimal.ZERO, profundidade))
      throw invalido("paredes: contorno retangular");
  }

  private BigDecimal comprimentoMetros(JsonNode parede) {
    JsonNode valores = parede.path("valores");
    JsonNode comprimento = valores.path("comprimento");
    if (!comprimento.isNumber()) throw invalido("paredes: comprimento");
    BigDecimal divisor =
        switch (valores.path("unidadeComprimento").textValue()) {
          case "cm" -> BigDecimal.valueOf(100);
          case "mm" -> BigDecimal.valueOf(1000);
          default -> BigDecimal.ONE;
        };
    return comprimento.decimalValue().divide(divisor);
  }

  private boolean posicao(JsonNode parede, BigDecimal x, BigDecimal z) {
    return igual(parede.path("origemX").decimalValue(), x)
        && igual(parede.path("origemZ").decimalValue(), z);
  }

  private boolean igual(BigDecimal primeiro, BigDecimal segundo) {
    return primeiro.subtract(segundo).abs().compareTo(TOLERANCIA_GEOMETRIA) <= 0;
  }

  private ResponseStatusException invalido(String caminho) {
    return ErrosSnapshot.invalido(caminho);
  }
}
