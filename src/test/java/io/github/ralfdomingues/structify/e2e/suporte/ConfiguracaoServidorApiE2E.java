package io.github.ralfdomingues.structify.e2e.suporte;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.servlet.server.ServletWebServerFactory;
import org.springframework.context.annotation.Bean;

/** Usa I/O assíncrono nos E2E para não depender dos pipes de seletor do JDK no Windows. */
@TestConfiguration(proxyBeanMethods = false)
class ConfiguracaoServidorApiE2E {
  @Bean
  ServletWebServerFactory servidorHttpE2E() {
    TomcatServletWebServerFactory factory = new TomcatServletWebServerFactory();
    factory.setPort(0);
    factory.setProtocol("org.apache.coyote.http11.Http11Nio2Protocol");
    return factory;
  }
}
