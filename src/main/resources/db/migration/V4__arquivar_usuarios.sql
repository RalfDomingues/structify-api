ALTER TABLE usuarios ADD COLUMN arquivado boolean NOT NULL DEFAULT false;

DROP INDEX usuarios_nome_unico_ci;
CREATE UNIQUE INDEX usuarios_nome_ativo_unico ON usuarios (lower(nome)) WHERE arquivado = false;
