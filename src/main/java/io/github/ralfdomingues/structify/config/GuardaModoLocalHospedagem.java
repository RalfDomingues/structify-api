package io.github.ralfdomingues.structify.config;

import java.util.Arrays;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** Impede que dados locais sem autenticação sejam ativados em uma instalação pública. */
@Component
public class GuardaModoLocalHospedagem implements InitializingBean {
  private final Environment ambiente;

  public GuardaModoLocalHospedagem(Environment ambiente) {
    this.ambiente = ambiente;
  }

  @Override
  public void afterPropertiesSet() {
    boolean perfilPublico =
        Arrays.stream(ambiente.getActiveProfiles())
            .anyMatch(
                perfil -> perfil.equalsIgnoreCase("prod") || perfil.equalsIgnoreCase("production"));
    boolean hospedagemPublica =
        ambiente.getProperty("structify.hosting.public", Boolean.class, false);
    boolean modoLocal =
        Arrays.stream(ambiente.getActiveProfiles())
                .anyMatch(perfil -> perfil.equals("local") || perfil.equals("test"))
            && ambiente.getProperty("structify.perfis-locais.enabled", Boolean.class, false);
    boolean rotasLocaisHabilitadas =
        ambiente.getProperty("structify.perfis-locais.enabled", Boolean.class, false);
    if ((perfilPublico || hospedagemPublica) && (modoLocal || rotasLocaisHabilitadas)) {
      throw new IllegalStateException(
          "Rotas de perfis locais sem autenticação não podem ser habilitadas em hospedagem pública");
    }
    if (hospedagemPublica
        && Arrays.stream(ambiente.getActiveProfiles())
            .anyMatch(perfil -> perfil.equals("local") || perfil.equals("test"))) {
      throw new IllegalStateException(
          "Perfis Spring local/test não podem ser usados em hospedagem pública");
    }
  }
}
