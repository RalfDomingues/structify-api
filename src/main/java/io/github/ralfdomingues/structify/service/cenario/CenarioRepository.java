package io.github.ralfdomingues.structify.service.cenario;

import io.github.ralfdomingues.structify.dominio.cenario.Cenario;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CenarioRepository extends JpaRepository<Cenario, UUID> {
  List<Cenario> findByUsuario_IdAndArquivadoFalseOrderByNomeAsc(UUID usuarioId);

  Optional<Cenario> findByIdAndUsuario_IdAndArquivadoFalse(UUID id, UUID usuarioId);

  boolean existsByUsuario_IdAndNomeIgnoreCaseAndArquivadoFalse(UUID usuarioId, String nome);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      "select c from Cenario c where c.id = :cenarioId and c.usuario.id = :usuarioId and c.arquivado = false")
  Optional<Cenario> bloquearAtivoDoPerfil(
      @Param("usuarioId") UUID usuarioId, @Param("cenarioId") UUID cenarioId);
}
