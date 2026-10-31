package io.github.ralfdomingues.structify.dominio.usuario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "contas")
public class Conta {
    @Id
    @Column(name = "usuario_id")
    private UUID usuarioId;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "senha_hash", nullable = false)
    private String senhaHash;

    @Column(nullable = false, length = 80)
    private String nome;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Column(name = "versao_sessao", nullable = false)
    private int versaoSessao;

    @Column(name = "falhas_troca_senha", nullable = false)
    private int falhasTrocaSenha;

    @Column(name = "bloqueio_troca_senha_ate")
    private Instant bloqueioTrocaSenhaAte;

    protected Conta() {}

    public Conta(UUID usuarioId, String email, String senhaHash, String nome) {
        this.usuarioId = usuarioId;
        this.email = email;
        this.senhaHash = senhaHash;
        this.nome = nome;
    }

    @PrePersist
    void antesDeCriar() { criadoEm = Instant.now(); }

    public UUID getUsuarioId() { return usuarioId; }
    public String getEmail() { return email; }
    public String getSenhaHash() { return senhaHash; }
    public String getNome() { return nome; }
    public int getVersaoSessao() { return versaoSessao; }
    public void trocarSenha(String novoHash) { senhaHash = novoHash; }
    public int invalidarSessoes() { return ++versaoSessao; }
    public Instant getBloqueioTrocaSenhaAte() { return bloqueioTrocaSenhaAte; }
    public void registrarFalhaTrocaSenha(Instant agora) {
        if (bloqueioTrocaSenhaAte != null && !agora.isBefore(bloqueioTrocaSenhaAte)) {
            falhasTrocaSenha = 0;
            bloqueioTrocaSenhaAte = null;
        }
        falhasTrocaSenha++;
        if (falhasTrocaSenha >= 3) bloqueioTrocaSenhaAte = agora.plusSeconds(600);
    }
    public void limparFalhasTrocaSenha() {
        falhasTrocaSenha = 0;
        bloqueioTrocaSenhaAte = null;
    }
}
