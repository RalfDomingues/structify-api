package io.github.ralfdomingues.structify.api.material;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ralfdomingues.structify.config.LimiteUsoCalculosPorConta;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.service.material.MaterialService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MaterialController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(LimiteUsoCalculosPorConta.class)
class MaterialControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private MaterialService materialService;

  @Test
  void deveListarMateriaisDisponiveis() throws Exception {
    when(materialService.listarDisponiveis())
        .thenReturn(
            List.of(Material.BLOCO_CERAMICO, Material.BLOCO_CONCRETO, Material.TABUA_E_MATA_JUNTA));

    mockMvc
        .perform(get("/api/materiais"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].codigo").value("BLOCO_CERAMICO"))
        .andExpect(jsonPath("$[0].nome").value("Bloco cerâmico"))
        .andExpect(jsonPath("$[0].unidadeEstimativa").value("un"))
        .andExpect(jsonPath("$[0].sistemaConstrutivo").value("ALVENARIA"))
        .andExpect(jsonPath("$[2].codigo").value("TABUA_E_MATA_JUNTA"))
        .andExpect(jsonPath("$[2].sistemaConstrutivo").value("TABUA_E_MATA_JUNTA"))
        .andExpect(jsonPath("$[0].percentualPerda").value(0))
        .andExpect(jsonPath("$[0].espessuraNominalMetros").value(0.09))
        .andExpect(jsonPath("$[0].espessurasReferenciaMetros[0]").value(0.09))
        .andExpect(jsonPath("$[0].espessurasReferenciaMetros[1]").value(0.115))
        .andExpect(jsonPath("$[0].espessurasReferenciaMetros[2]").value(0.14))
        .andExpect(jsonPath("$[2].espessuraNominalMetros").value(0.10))
        .andExpect(jsonPath("$[2].espessurasReferenciaMetros").isEmpty())
        .andExpect(jsonPath("$[1].codigo").value("BLOCO_CONCRETO"));
  }
}
