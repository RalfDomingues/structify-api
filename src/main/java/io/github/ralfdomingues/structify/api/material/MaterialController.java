package io.github.ralfdomingues.structify.api.material;

import io.github.ralfdomingues.structify.dominio.estimativa.alvenaria.ComposicaoAlvenariaSinapi;
import io.github.ralfdomingues.structify.dominio.material.Material;
import io.github.ralfdomingues.structify.dominio.material.SistemaConstrutivo;
import io.github.ralfdomingues.structify.service.material.MaterialService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/materiais")
public class MaterialController {

  private final MaterialService materialService;

  public MaterialController(MaterialService materialService) {
    this.materialService = materialService;
  }

  @GetMapping
  public List<MaterialResponse> listar() {
    return materialService.listarDisponiveis().stream().map(this::paraResponse).toList();
  }

  private MaterialResponse paraResponse(Material material) {
    return new MaterialResponse(
        material.codigo(),
        material.nome(),
        material.sistemaConstrutivo().name(),
        material.unidadeEstimativa(),
        material.percentualPerda(),
        material.espessuraNominalMetros(),
        material.sistemaConstrutivo() == SistemaConstrutivo.ALVENARIA
            ? ComposicaoAlvenariaSinapi.espessurasReferencia(material)
            : List.of());
  }
}
