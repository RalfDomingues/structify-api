package io.github.ralfdomingues.structify.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableConfigurationProperties(CorsProperties.class)
public class CorsConfig implements WebMvcConfigurer {

  private final CorsProperties corsProperties;

  public CorsConfig(CorsProperties corsProperties) {
    this.corsProperties = corsProperties;
  }

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    registry
        .addMapping("/api/autenticacao/**")
        .allowedOrigins(corsProperties.allowedOriginsArray())
        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
        .allowedHeaders("Content-Type", "X-XSRF-TOKEN")
        .allowCredentials(true);
    registry
        .addMapping("/api/projetos/**")
        .allowedOrigins(corsProperties.allowedOriginsArray())
        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
        .allowedHeaders("Content-Type", "X-XSRF-TOKEN")
        .allowCredentials(true);
    for (String caminho :
        new String[] {
          "/api/analises-geometricas/**",
          "/api/vigas-compartilhadas/**",
          "/api/pilares-compartilhados/**"
        }) {
      registry
          .addMapping(caminho)
          .allowedOrigins(corsProperties.allowedOriginsArray())
          .allowedMethods("POST", "OPTIONS")
          .allowedHeaders("Content-Type", "X-XSRF-TOKEN")
          .allowCredentials(true);
    }
    registry
        .addMapping("/api/**")
        .allowedOrigins(corsProperties.allowedOriginsArray())
        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
        .allowedHeaders("Content-Type", "X-XSRF-TOKEN")
        .allowCredentials(false);
  }
}
