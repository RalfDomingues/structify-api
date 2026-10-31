# Hospedagem de staging no Lightsail

Esta configuração foi recuperada da instância `structify-staging`. Ela mantém API e PostgreSQL sem portas públicas; o Caddy atende nas portas 80 e 443, e a interface fica vinculada a `127.0.0.1:14200` no host.

## Estrutura esperada

Mantenha os dois repositórios privados lado a lado dentro de `/home/ubuntu/structify`:

- `/home/ubuntu/structify/api`: repositório `structify-api`
- `/home/ubuntu/structify/web`: repositório `structify-web`
- `/home/ubuntu/structify/.env`: variáveis secretas e valores específicos do ambiente, fora do Git

O arquivo `.env` precisa conter `POSTGRES_USER`, `POSTGRES_PASSWORD` e `CORS_ALLOWED_ORIGINS` com a origem HTTPS pública exata. Restrinja suas permissões no host.

## Aplicar atualização no servidor

Depois de atualizar os dois repositórios para a revisão desejada, rode a partir de `/home/ubuntu/structify/api`:

```bash
docker compose --env-file ../.env -f compose.staging.yaml config
docker compose --env-file ../.env -f compose.staging.yaml up -d --build
```

Confira os serviços com:

```bash
docker compose --env-file ../.env -f compose.staging.yaml ps
```

A configuração do Compose não transfere nem cria o `.env`; mantenha os segredos existentes e faça backup antes de qualquer alteração destrutiva.

## Limites conhecidos

Este arquivo registra a configuração observada em staging. Ele não comprova que os requisitos P0 de produção foram resolvidos. A política CSP está em modo `Report-Only`; continuam necessários revisão de firewall/SSH e segredos, proteções contra abuso, modo local fail-closed e backup com restauração testada antes de convidar usuários.