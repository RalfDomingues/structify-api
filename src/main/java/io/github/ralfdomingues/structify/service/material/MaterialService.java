package io.github.ralfdomingues.structify.service.material;

import io.github.ralfdomingues.structify.dominio.material.Material;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class MaterialService {

  public List<Material> listarDisponiveis() {
    return Material.listarDisponiveis();
  }
}
