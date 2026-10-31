ALTER TABLE contas ADD COLUMN falhas_troca_senha integer NOT NULL DEFAULT 0;
ALTER TABLE contas ADD COLUMN bloqueio_troca_senha_ate timestamp with time zone;
