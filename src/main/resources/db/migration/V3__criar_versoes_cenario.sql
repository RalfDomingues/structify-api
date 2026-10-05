ALTER TABLE cenarios
    ADD COLUMN proxima_versao bigint NOT NULL DEFAULT 1,
    ADD COLUMN versao_atual_id uuid,
    ADD CONSTRAINT cenarios_proxima_versao_positiva CHECK (proxima_versao > 0);

CREATE TABLE versoes_cenario (
    id uuid PRIMARY KEY,
    cenario_id uuid NOT NULL REFERENCES cenarios(id),
    numero_versao bigint NOT NULL CHECK (numero_versao > 0),
    versao_pai_id uuid,
    autor_id uuid NOT NULL REFERENCES usuarios(id),
    formato_versao integer NOT NULL CHECK (formato_versao > 0),
    snapshot jsonb NOT NULL,
    criado_em timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT versoes_cenario_numero_unico UNIQUE (cenario_id, numero_versao),
    CONSTRAINT versoes_cenario_cenario_id_id_unico UNIQUE (cenario_id, id),
    CONSTRAINT versoes_cenario_pai_no_mesmo_cenario
        FOREIGN KEY (cenario_id, versao_pai_id) REFERENCES versoes_cenario(cenario_id, id)
);

ALTER TABLE cenarios
    ADD CONSTRAINT cenarios_versao_atual_do_proprio_cenario
        FOREIGN KEY (id, versao_atual_id) REFERENCES versoes_cenario(cenario_id, id);

CREATE INDEX versoes_cenario_historico_idx ON versoes_cenario (cenario_id, numero_versao DESC);
