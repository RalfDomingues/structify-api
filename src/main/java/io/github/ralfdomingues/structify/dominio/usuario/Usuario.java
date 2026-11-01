package io.github.ralfdomingues.structify.dominio.usuario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "usuarios")
public class Usuario {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(nullable = false, length = 80)
  private String nome;

  @Column(nullable = false)
  private boolean arquivado;

  @Column(name = "criado_em", nullable = false)
  private Instant criadoEm;

  @Column(name = "atualizado_em", nullable = false)
  private Instant atualizadoEm;

  protected Usuario() {}

  public Usuario(String nome) {
    this.nome = nome;
  }

  @PrePersist
  void antesDeCriar() {
    Instant agora = Instant.now();
    criadoEm = agora;
    atualizadoEm = agora;
  }

  @PreUpdate
  void antesDeAtualizar() {
    atualizadoEm = Instant.now();
  }

  public UUID getId() {
    return id;
  }

  public String getNome() {
    return nome;
  }

  public boolean isArquivado() {
    return arquivado;
  }

  public Instant getCriadoEm() {
    return criadoEm;
  }

  public Instant getAtualizadoEm() {
    return atualizadoEm;
  }

  public void renomear(String novoNome) {
    nome = novoNome;
  }

  public void arquivar() {
    arquivado = true;
  }
}
