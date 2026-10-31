# Hospedagem de staging no Lightsail

Esta configuração foi recuperada da instância `structify-staging`. Ela mantém API e PostgreSQL sem portas públicas; o Caddy atende nas portas 80 e 443, e a interface fica vinculada a `127.0.0.1:14200` no host.

## Estrutura esperada

Mantenha os dois repositórios privados lado a lado dentro de `/home/ubuntu/structify`:

- `/home/ubuntu/structify/api`: repositório `structify-api`
- `/home/ubuntu/structify/web`: repositório `structify-web`
- `/home/ubuntu/structify/.env`: valores secretos e específicos do ambiente; este arquivo permanece fora do Git

O modelo versionado em `staging.env.example` documenta os nomes das variáveis esperadas. O `.env` usado pelo Compose contém `POSTGRES_USER`, `POSTGRES_PASSWORD` e `CORS_ALLOWED_ORIGINS`. Para o endereço público atual, CORS deve corresponder exatamente a `https://structify.duckdns.org`.

**Na instância já configurada, não substitua nem recrie o `.env`.** Preserve os valores atuais do banco; trocar usuário ou senha sem atualizar o PostgreSQL pode interromper a aplicação. Em uma instalação nova, copie o modelo para o diretório pai, preencha credenciais próprias e restrinja as permissões:

```bash
cp staging.env.example ../.env
chmod 600 ../.env
```

## Aplicar atualização no servidor

Depois de atualizar os dois repositórios para as revisões desejadas, rode a partir de `/home/ubuntu/structify/api`:

```bash
docker compose --env-file ../.env -f compose.staging.yaml config
docker compose --env-file ../.env -f compose.staging.yaml up -d --build
```

Confira os serviços com:

```bash
docker compose --env-file ../.env -f compose.staging.yaml ps
```

A configuração do Compose não transfere nem cria o `.env`; faça backup seguro desse arquivo antes de alterações operacionais.

## Limites conhecidos

Este arquivo registra a configuração observada em staging. Ele não comprova que os requisitos P0 de produção foram resolvidos. A política CSP está em modo `Report-Only`; continuam necessários revisão de firewall/SSH e segredos, proteções contra abuso, modo local fail-closed e backup com restauração testada antes de convidar usuários.