package io.github.ralfdomingues.structify.service.cenario;

import io.github.ralfdomingues.structify.dominio.cenario.VersaoCenario;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VersaoCenarioRepository extends JpaRepository<VersaoCenario, UUID> {
  List<VersaoCenario> findByCenario_IdOrderByNumeroVersaoAsc(UUID cenarioId);
}
