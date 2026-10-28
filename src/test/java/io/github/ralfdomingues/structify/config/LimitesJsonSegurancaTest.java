package io.github.ralfdomingues.structify.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.fasterxml.jackson.core.exc.StreamConstraintsException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import java.math.BigDecimal;

class LimitesJsonSegurancaTest {
    private final ObjectMapper json;

    LimitesJsonSegurancaTest() {
        var construtor = new Jackson2ObjectMapperBuilder();
        new JsonSegurancaConfig().limitesLeituraJson().customize(construtor);
        json = construtor.build();
    }

    @Test
    void aceitaEntradasNosLimitesDeAninhamentoENumero() throws Exception {
        String aninhamento = "[".repeat(100) + "0" + "]".repeat(100);
        String numero = "{" + "\"valor\":" + "9".repeat(128) + "}";
        json.readTree(aninhamento);
        json.readTree(numero);
    }

    @Test
    void rejeitaJsonComAninhamentoExcessivoAntesDeMapearDto() {
        String entrada = "[".repeat(101) + "0" + "]".repeat(101);
        assertThatCode(() -> new ObjectMapper().readTree(entrada)).doesNotThrowAnyException();
        assertThatThrownBy(() -> json.readTree(entrada)).isInstanceOf(StreamConstraintsException.class);
    }

    @Test
    void rejeitaTokenNumericoDePrecisaoExcessivaAntesDeCriarBigDecimalGrande() {
        String entrada = "{" + "\"valor\":" + "9".repeat(129) + "}";
        assertThatCode(() -> new ObjectMapper().readTree(entrada)).doesNotThrowAnyException();
        assertThatThrownBy(() -> json.readTree(entrada)).isInstanceOf(StreamConstraintsException.class);
    }

    @Test
    void rejeitaExpoenteDecimalPatologicoEmDto() throws Exception {
        String entrada = "{\"valor\":1e-999999999}";
        assertThatCode(() -> new ObjectMapper().readValue(entrada, Numero.class)).doesNotThrowAnyException();
        assertThatThrownBy(() -> json.readValue(entrada, Numero.class))
            .isInstanceOf(JsonMappingException.class);
    }

    private record Numero(BigDecimal valor) { }
}
