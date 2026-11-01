package io.github.ralfdomingues.structify.dominio.cenario;

import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cenarios")
public class Cenario {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "usuario_id", nullable = false)
  private Usuario usuario;

  @Column(nullable = false, length = 100)
  private String nome;

  @Column(nullable = false)
  private boolean arquivado;

  @Column(name = "proxima_versao", nullable = false)
  private long proximaVersao = 1;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "versao_atual_id")
  private VersaoCenario versaoAtual;

  @Column(name = "criado_em", nullable = false)
  private Instant criadoEm;

  @Column(name = "atualizado_em", nullable = false)
  private Instant atualizadoEm;

  protected Cenario() {}

  public Cenario(Usuario usuario, String nome) {
    this.usuario = usuario;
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

  public UUID getUsuarioId() {
    return usuario.getId();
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

  public long getProximaVersao() {
    return proximaVersao;
  }

  public VersaoCenario getVersaoAtual() {
    return versaoAtual;
  }

  public void renomear(String nome) {
    this.nome = nome;
  }

  public void arquivar() {
    arquivado = true;
  }

  public void registrarVersao(VersaoCenario versao) {
    versaoAtual = versao;
    proximaVersao = versao.getNumeroVersao() + 1;
  }

  public void registrarVersaoSelecionada(VersaoCenario versao) {
    versaoAtual = versao;
  }
}
