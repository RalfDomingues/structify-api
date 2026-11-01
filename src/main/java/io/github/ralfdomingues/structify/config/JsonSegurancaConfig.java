package io.github.ralfdomingues.structify.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.databind.module.SimpleModule;
import java.io.IOException;
import java.math.BigDecimal;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Limita a complexidade sintática antes da validação dos DTOs. */
@Configuration
public class JsonSegurancaConfig {
  @Bean
  Jackson2ObjectMapperBuilderCustomizer limitesLeituraJson() {
    var limites =
        StreamReadConstraints.builder()
            .maxNestingDepth(100)
            .maxNumberLength(128)
            .maxStringLength(1_000_000)
            .build();
    return construtor ->
        construtor.postConfigurer(
            mapeador -> {
              mapeador.getFactory().setStreamReadConstraints(limites);
              var decimaisLimitados = new SimpleModule("structify-limites-decimais");
              decimaisLimitados.addDeserializer(
                  BigDecimal.class, new DecimalLimitadoDeserializer());
              mapeador.registerModule(decimaisLimitados);
            });
  }

  private static final class DecimalLimitadoDeserializer extends StdDeserializer<BigDecimal> {
    private DecimalLimitadoDeserializer() {
      super(BigDecimal.class);
    }

    @Override
    public BigDecimal deserialize(JsonParser parser, DeserializationContext contexto)
        throws IOException {
      if (!parser.currentToken().isNumeric())
        return (BigDecimal) contexto.handleUnexpectedToken(BigDecimal.class, parser);
      BigDecimal valor = parser.getDecimalValue();
      if (valor.scale() < -100 || valor.scale() > 100)
        throw JsonMappingException.from(parser, "Precisão decimal excede o limite permitido");
      return valor;
    }
  }
}
