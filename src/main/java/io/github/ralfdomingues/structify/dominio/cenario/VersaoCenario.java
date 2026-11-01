package io.github.ralfdomingues.structify.dominio.cenario;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.ralfdomingues.structify.dominio.usuario.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "versoes_cenario")
public class VersaoCenario {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "cenario_id", nullable = false)
  private Cenario cenario;

  @Column(name = "numero_versao", nullable = false)
  private long numeroVersao;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "versao_pai_id")
  private VersaoCenario versaoPai;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "autor_id", nullable = false)
  private Usuario autor;

  @Column(name = "formato_versao", nullable = false)
  private int formatoVersao;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "snapshot", nullable = false, columnDefinition = "jsonb")
  private JsonNode snapshot;

  @Column(name = "criado_em", nullable = false)
  private Instant criadoEm;

  protected VersaoCenario() {}

  public VersaoCenario(
      Cenario cenario,
      VersaoCenario versaoPai,
      Usuario autor,
      int formatoVersao,
      JsonNode snapshot) {
    this.cenario = cenario;
    this.versaoPai = versaoPai;
    this.autor = autor;
    this.formatoVersao = formatoVersao;
    this.snapshot = snapshot;
    this.numeroVersao = cenario.getProximaVersao();
    this.criadoEm = Instant.now();
  }

  public UUID getId() {
    return id;
  }

  public UUID getCenarioId() {
    return cenario.getId();
  }

  public long getNumeroVersao() {
    return numeroVersao;
  }

  public UUID getVersaoPaiId() {
    return versaoPai == null ? null : versaoPai.getId();
  }

  public UUID getAutorId() {
    return autor.getId();
  }

  public int getFormatoVersao() {
    return formatoVersao;
  }

  public JsonNode getSnapshot() {
    return snapshot;
  }

  public Instant getCriadoEm() {
    return criadoEm;
  }
}
