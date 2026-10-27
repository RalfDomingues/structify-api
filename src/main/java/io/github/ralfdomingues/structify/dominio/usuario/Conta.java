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
    public void trocarSenha(String novoHash) { senhaHash = novoHash; }
}
