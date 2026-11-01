package io.github.ralfdomingues.structify.service.cenario;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.ralfdomingues.structify.dominio.cenario.Cenario;
import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import io.github.ralfdomingues.structify.service.usuario.UsuarioRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CenarioServiceTest {
  @Mock CenarioRepository cenarios;
  @Mock UsuarioRepository usuarios;

  @Test
  void arquivaProjetoAtivoSemExcluirRegistro() {
    UUID usuarioId = UUID.randomUUID();
    UUID cenarioId = UUID.randomUUID();
    Usuario usuario = new Usuario("Ana");
    Cenario cenario = new Cenario(usuario, "Casa");
    CenarioService service = new CenarioService(cenarios, usuarios);
    when(usuarios.findByIdAndArquivadoFalse(usuarioId)).thenReturn(Optional.of(usuario));
    when(cenarios.findByIdAndUsuario_IdAndArquivadoFalse(cenarioId, usuarioId))
        .thenReturn(Optional.of(cenario));

    service.arquivar(usuarioId, cenarioId);

    assertTrue(cenario.isArquivado());
    verify(usuarios).findByIdAndArquivadoFalse(usuarioId);
    verify(cenarios).findByIdAndUsuario_IdAndArquivadoFalse(cenarioId, usuarioId);
    verify(cenarios, never()).delete(any(Cenario.class));
  }
}
