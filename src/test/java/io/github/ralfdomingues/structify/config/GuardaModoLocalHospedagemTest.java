package io.github.ralfdomingues.structify.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class GuardaModoLocalHospedagemTest {
  @Test
  void recusaRotasLocaisHabilitadasNoPerfilProd() {
    var ambiente = new MockEnvironment();
    ambiente.setActiveProfiles("prod");
    ambiente.setProperty("structify.perfis-locais.enabled", "true");

    assertThatThrownBy(() -> new GuardaModoLocalHospedagem(ambiente).afterPropertiesSet())
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("hospedagem pública");
  }

  @Test
  void recusaRotasLocaisNaHospedagemPublicaMesmoSemPerfilProd() {
    var ambiente = new MockEnvironment();
    ambiente.setProperty("structify.hosting.public", "true");
    ambiente.setProperty("structify.perfis-locais.enabled", "true");

    assertThatThrownBy(() -> new GuardaModoLocalHospedagem(ambiente).afterPropertiesSet())
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("hospedagem pública");
  }

  @Test
  void recusaPerfilSpringLocalQuandoHospedagemPublicaEstaAtiva() {
    var ambiente = new MockEnvironment();
    ambiente.setActiveProfiles("local");
    ambiente.setProperty("structify.hosting.public", "true");
    ambiente.setProperty("structify.perfis-locais.enabled", "false");

    assertThatThrownBy(() -> new GuardaModoLocalHospedagem(ambiente).afterPropertiesSet())
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("Perfis Spring local/test");
  }

  @Test
  void permiteModoLocalForaDaHospedagemPublica() {
    var ambiente = new MockEnvironment();
    ambiente.setActiveProfiles("local");
    ambiente.setProperty("structify.perfis-locais.enabled", "true");

    assertThatCode(() -> new GuardaModoLocalHospedagem(ambiente).afterPropertiesSet())
        .doesNotThrowAnyException();
  }
}
