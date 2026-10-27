CREATE TABLE contas (
    usuario_id uuid PRIMARY KEY REFERENCES usuarios(id),
    email varchar(254) NOT NULL UNIQUE,
    senha_hash varchar(255) NOT NULL,
    nome varchar(80) NOT NULL,
    criado_em timestamp with time zone NOT NULL
);
