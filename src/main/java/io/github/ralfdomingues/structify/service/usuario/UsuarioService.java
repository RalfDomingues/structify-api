package io.github.ralfdomingues.structify.service.usuario;

import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import io.github.ralfdomingues.structify.service.comum.TradutorConflitoUnicidadeLocal;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@ConditionalOnProperty(name = "structify.perfis-locais.enabled", havingValue = "true")
public class UsuarioService {

  private final UsuarioRepository repository;

  public UsuarioService(UsuarioRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public List<Usuario> listar() {
    return repository.findAllByArquivadoFalseOrderByNomeAsc();
  }

  @Transactional
  public Usuario criar(String nome) {
    String normalizado = normalizar(nome);
    validarNomeDisponivel(normalizado);
    return TradutorConflitoUnicidadeLocal.executar(
        () -> repository.saveAndFlush(new Usuario(normalizado)),
        "Já existe um perfil com esse nome");
  }

  @Transactional
  public Usuario renomear(UUID id, String nome) {
    Usuario usuario = obterAtivo(id);
    String normalizado = normalizar(nome);
    if (usuario.getNome().equals(normalizado)) return usuario;
    if (!usuario.getNome().equalsIgnoreCase(normalizado)) validarNomeDisponivel(normalizado);
    usuario.renomear(normalizado);
    return TradutorConflitoUnicidadeLocal.executar(
        () -> repository.saveAndFlush(usuario), "Já existe um perfil com esse nome");
  }

  @Transactional
  public void arquivar(UUID id) {
    obterAtivo(id).arquivar();
  }

  private Usuario obterAtivo(UUID id) {
    return repository
        .findByIdAndArquivadoFalse(id)
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil não encontrado"));
  }

  private String normalizar(String nome) {
    return NormalizadorNomeLocal.normalizar(
        nome, 80, "O nome do perfil deve ter entre 1 e 80 caracteres");
  }

  private void validarNomeDisponivel(String nome) {
    if (repository.existsByNomeIgnoreCaseAndArquivadoFalse(nome)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um perfil com esse nome");
    }
  }
}
