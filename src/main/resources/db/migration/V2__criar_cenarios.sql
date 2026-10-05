CREATE TABLE cenarios (
    id uuid PRIMARY KEY,
    usuario_id uuid NOT NULL REFERENCES usuarios(id),
    nome varchar(100) NOT NULL,
    arquivado boolean NOT NULL DEFAULT false,
    criado_em timestamptz NOT NULL DEFAULT now(),
    atualizado_em timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT cenarios_nome_nao_vazio CHECK (length(btrim(nome)) > 0)
);

CREATE UNIQUE INDEX cenarios_usuario_nome_ativo_unico ON cenarios (usuario_id, lower(nome)) WHERE arquivado = false;
