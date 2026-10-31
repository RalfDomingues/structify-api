package io.github.ralfdomingues.structify.service.usuario;

import io.github.ralfdomingues.structify.dominio.usuario.Conta;
import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import java.time.Instant;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ContaService {
    private final ContaRepository contas;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder senhas;

    public ContaService(ContaRepository contas, UsuarioRepository usuarios, PasswordEncoder senhas) {
        this.contas = contas;
        this.usuarios = usuarios;
        this.senhas = senhas;
    }

    @Transactional
    public Conta cadastrar(String nome, String email, String senha) {
        validarTamanhoBcrypt(senha);
        String normalizado = normalizarEmail(email);
        if (contas.existsByEmail(normalizado)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "E-mail já cadastrado");
        }
        // O nome interno é opaco e único: perfis locais antigos nunca são reivindicados pelo nome.
        Usuario usuario = usuarios.saveAndFlush(new Usuario("Conta " + UUID.randomUUID()));
        try {
            return contas.saveAndFlush(new Conta(usuario.getId(), normalizado, senhas.encode(senha), nome.trim()));
        } catch (DataIntegrityViolationException conflito) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "E-mail já cadastrado", conflito);
        }
    }

    @Transactional(readOnly = true)
    public Conta obter(UUID usuarioId) {
        return contas.findById(usuarioId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sessão inválida"));
    }

    @Transactional(noRollbackFor = SenhaAtualIncorretaException.class)
    public int trocarSenha(UUID usuarioId, String senhaAtual, String novaSenha) {
        validarTamanhoBcrypt(novaSenha);
        Conta conta = contas.findPorIdParaAtualizar(usuarioId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sessão inválida"));
        Instant agora = Instant.now();
        Instant bloqueioAte = conta.getBloqueioTrocaSenhaAte();
        if (bloqueioAte != null && agora.isBefore(bloqueioAte)) {
            long segundos = Math.max(1, (bloqueioAte.toEpochMilli() - agora.toEpochMilli() + 999) / 1000);
            throw new TrocaSenhaBloqueadaException(segundos);
        }
        if (!senhas.matches(senhaAtual, conta.getSenhaHash())) {
            conta.registrarFalhaTrocaSenha(agora);
            throw new SenhaAtualIncorretaException();
        }
        conta.trocarSenha(senhas.encode(novaSenha));
        conta.limparFalhasTrocaSenha();
        return conta.invalidarSessoes();
    }

    public static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean excedeLimiteBcrypt(String senha) {
        return senha.getBytes(StandardCharsets.UTF_8).length > 72;
    }

    private void validarTamanhoBcrypt(String senha) {
        if (excedeLimiteBcrypt(senha)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "A senha ultrapassa o limite de 72 bytes aceito pelo algoritmo de hash");
        }
    }
}
