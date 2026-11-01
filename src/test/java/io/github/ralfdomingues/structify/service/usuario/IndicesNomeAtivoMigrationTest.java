package io.github.ralfdomingues.structify.service.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

class IndicesNomeAtivoMigrationTest {
  private JdbcTemplate jdbc;

  @BeforeEach
  void criaSchemaDeTeste() {
    var dataSource =
        new DriverManagerDataSource(
            "jdbc:h2:mem:"
                + UUID.randomUUID().toString().replace("-", "")
                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
            "sa",
            "");
    new ResourceDatabasePopulator(
            new ClassPathResource("db/test-migration/V1__esquema_api_em_memoria.sql"))
        .execute(dataSource);
    jdbc = new JdbcTemplate(dataSource);
  }

  @Test
  void preservaUnicidadeCaseInsensitiveDosAtivosEPermiteRepeticaoDosArquivados() {
    UUID usuarioArquivado = UUID.randomUUID();
    UUID usuarioAtivo = UUID.randomUUID();
    inserirUsuario(usuarioArquivado, "Obra", true);
    inserirUsuario(usuarioAtivo, "OBRA", false);
    assertThatThrownBy(() -> inserirUsuario(UUID.randomUUID(), "obra", false))
        .isInstanceOf(DuplicateKeyException.class);

    inserirUsuario(UUID.randomUUID(), "Obra", true);
    assertThat(
            jdbc.queryForObject(
                "SELECT COUNT(*) FROM usuarios WHERE arquivado = false", Integer.class))
        .isEqualTo(1);
  }

  @Test
  void restringeNomesAtivosPorUsuarioENaoRestringeRegistrosArquivados() {
    UUID proprietario = UUID.randomUUID();
    UUID outroProprietario = UUID.randomUUID();
    inserirUsuario(proprietario, "Ana", false);
    inserirUsuario(outroProprietario, "Bia", false);
    inserirCenario(UUID.randomUUID(), proprietario, "Casa", false);
    inserirCenario(UUID.randomUUID(), outroProprietario, "CASA", false);
    assertThatThrownBy(() -> inserirCenario(UUID.randomUUID(), proprietario, "casa", false))
        .isInstanceOf(DuplicateKeyException.class);

    inserirCenario(UUID.randomUUID(), proprietario, "Casa", true);
    inserirCenario(UUID.randomUUID(), proprietario, "CASA", true);
    assertThat(
            jdbc.queryForObject(
                "SELECT COUNT(*) FROM cenarios WHERE arquivado = false", Integer.class))
        .isEqualTo(2);
  }

  private void inserirUsuario(UUID id, String nome, boolean arquivado) {
    jdbc.update(
        "INSERT INTO usuarios (id, nome, arquivado, criado_em, atualizado_em) VALUES (?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
        id,
        nome,
        arquivado);
  }

  private void inserirCenario(UUID id, UUID usuarioId, String nome, boolean arquivado) {
    jdbc.update(
        "INSERT INTO cenarios (id, usuario_id, nome, arquivado, criado_em, atualizado_em) VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
        id,
        usuarioId,
        nome,
        arquivado);
  }
}
