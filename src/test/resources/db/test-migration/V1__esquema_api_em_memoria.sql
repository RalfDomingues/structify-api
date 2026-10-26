CREATE DOMAIN IF NOT EXISTS jsonb AS JSON;

CREATE TABLE usuarios (
    id uuid PRIMARY KEY,
    nome varchar(80) NOT NULL,
    arquivado boolean NOT NULL DEFAULT false,
    criado_em timestamp with time zone NOT NULL,
    atualizado_em timestamp with time zone NOT NULL,
    nome_ativo varchar(80) GENERATED ALWAYS AS (CASE WHEN arquivado = false THEN lower(nome) ELSE NULL END),
    CONSTRAINT usuarios_nome_nao_vazio CHECK (length(trim(nome)) > 0)
);

CREATE UNIQUE INDEX usuarios_nome_ativo_unico ON usuarios (nome_ativo);

CREATE TABLE cenarios (
    id uuid PRIMARY KEY,
    usuario_id uuid NOT NULL REFERENCES usuarios(id),
    nome varchar(100) NOT NULL,
    arquivado boolean NOT NULL DEFAULT false,
    proxima_versao bigint NOT NULL DEFAULT 1,
    versao_atual_id uuid,
    criado_em timestamp with time zone NOT NULL,
    atualizado_em timestamp with time zone NOT NULL,
    nome_ativo varchar(100) GENERATED ALWAYS AS (CASE WHEN arquivado = false THEN lower(nome) ELSE NULL END),
    CONSTRAINT cenarios_nome_nao_vazio CHECK (length(trim(nome)) > 0),
    CONSTRAINT cenarios_proxima_versao_positiva CHECK (proxima_versao > 0)
);

CREATE UNIQUE INDEX cenarios_usuario_nome_ativo_unico ON cenarios (usuario_id, nome_ativo);

CREATE TABLE versoes_cenario (
    id uuid PRIMARY KEY,
    cenario_id uuid NOT NULL REFERENCES cenarios(id),
    numero_versao bigint NOT NULL CHECK (numero_versao > 0),
    versao_pai_id uuid,
    autor_id uuid NOT NULL REFERENCES usuarios(id),
    formato_versao integer NOT NULL CHECK (formato_versao > 0),
    snapshot jsonb NOT NULL,
    criado_em timestamp with time zone NOT NULL,
    CONSTRAINT versoes_cenario_numero_unico UNIQUE (cenario_id, numero_versao),
    CONSTRAINT versoes_cenario_cenario_id_id_unico UNIQUE (cenario_id, id),
    CONSTRAINT versoes_cenario_pai_no_mesmo_cenario
        FOREIGN KEY (cenario_id, versao_pai_id) REFERENCES versoes_cenario(cenario_id, id)
);

ALTER TABLE cenarios ADD CONSTRAINT cenarios_versao_atual_do_proprio_cenario
    FOREIGN KEY (id, versao_atual_id) REFERENCES versoes_cenario(cenario_id, id);

CREATE INDEX versoes_cenario_historico_idx ON versoes_cenario (cenario_id, numero_versao DESC);
