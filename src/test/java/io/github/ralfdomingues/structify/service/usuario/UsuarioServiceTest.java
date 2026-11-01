package io.github.ralfdomingues.structify.service.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {
  @Mock UsuarioRepository repository;
  UsuarioService service;

  @BeforeEach
  void preparar() {
    service = new UsuarioService(repository);
  }

  @Test
  void criaPerfilComNomeNormalizado() {
    when(repository.saveAndFlush(any(Usuario.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    assertEquals("Ana", service.criar("  Ana  ").getNome());
    verify(repository).existsByNomeIgnoreCaseAndArquivadoFalse("Ana");
  }

  @Test
  void rejeitaNomeRepetido() {
    when(repository.existsByNomeIgnoreCaseAndArquivadoFalse("Ana")).thenReturn(true);
    ResponseStatusException erro =
        assertThrows(ResponseStatusException.class, () -> service.criar("Ana"));
    assertEquals(HttpStatus.CONFLICT, erro.getStatusCode());
  }

  @Test
  void renomeiaPerfilExistente() {
    UUID id = UUID.randomUUID();
    Usuario usuario = new Usuario("Ana");
    when(repository.findByIdAndArquivadoFalse(id)).thenReturn(Optional.of(usuario));
    when(repository.saveAndFlush(usuario)).thenReturn(usuario);
    assertEquals("Bia", service.renomear(id, " Bia ").getNome());
  }

  @Test
  void arquivaPerfilSemExcluirRegistro() {
    UUID id = UUID.randomUUID();
    Usuario usuario = new Usuario("Ana");
    when(repository.findByIdAndArquivadoFalse(id)).thenReturn(Optional.of(usuario));

    service.arquivar(id);

    assertTrue(usuario.isArquivado());
    verify(repository).findByIdAndArquivadoFalse(id);
    verify(repository, never()).delete(any(Usuario.class));
  }
}
