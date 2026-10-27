CREATE TABLE contas (
    usuario_id uuid PRIMARY KEY REFERENCES usuarios(id),
    email varchar(254) NOT NULL,
    senha_hash varchar(255) NOT NULL,
    nome varchar(80) NOT NULL,
    criado_em timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT contas_email_normalizado CHECK (email = lower(btrim(email))),
    CONSTRAINT contas_nome_nao_vazio CHECK (length(btrim(nome)) > 0)
);

CREATE UNIQUE INDEX contas_email_unico ON contas (email);
