package io.github.ralfdomingues.structify.service.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class UsuarioRepositoryIntegrationTest {
  @Autowired UsuarioRepository repository;

  @Test
  void persistePerfilComUuidNoBancoEmMemoria() {
    Usuario salvo = repository.saveAndFlush(new Usuario("Perfil de integração"));
    assertNotNull(salvo.getId());
    assertNotNull(salvo.getCriadoEm());
    assertEquals(
        "Perfil de integração", repository.findById(salvo.getId()).orElseThrow().getNome());
  }
}
