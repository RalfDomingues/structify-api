package io.github.ralfdomingues.structify.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "structify.cors")
public record CorsProperties(List<String> allowedOrigins) {

  public String[] allowedOriginsArray() {
    return allowedOrigins.toArray(String[]::new);
  }
}
