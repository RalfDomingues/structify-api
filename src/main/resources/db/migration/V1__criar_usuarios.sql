CREATE TABLE usuarios (
    id uuid PRIMARY KEY,
    nome varchar(80) NOT NULL,
    criado_em timestamptz NOT NULL DEFAULT now(),
    atualizado_em timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT usuarios_nome_nao_vazio CHECK (length(btrim(nome)) > 0)
);

CREATE UNIQUE INDEX usuarios_nome_unico_ci ON usuarios (lower(nome));
