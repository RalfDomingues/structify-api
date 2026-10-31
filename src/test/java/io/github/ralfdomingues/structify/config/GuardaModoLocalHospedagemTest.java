package io.github.ralfdomingues.structify.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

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
    void permiteModoLocalForaDaHospedagemPublica() {
		var ambiente = new MockEnvironment();
		ambiente.setActiveProfiles("local");
		ambiente.setProperty("structify.perfis-locais.enabled", "true");

        assertThatCode(() -> new GuardaModoLocalHospedagem(ambiente).afterPropertiesSet())
            .doesNotThrowAnyException();
    }
}
