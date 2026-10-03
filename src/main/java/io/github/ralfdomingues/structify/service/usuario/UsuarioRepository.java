package io.github.ralfdomingues.structify.service.usuario;

import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {
	List<Usuario> findAllByOrderByNomeAsc();
	boolean existsByNomeIgnoreCase(String nome);
}
