# Hospedagem de staging no Lightsail

Esta configuração foi recuperada da instância `structify-staging`. Ela mantém API e PostgreSQL sem portas públicas; o Caddy atende nas portas 80 e 443, e a interface fica vinculada a `127.0.0.1:14200` no host.

## Estrutura esperada

Mantenha os dois repositórios privados lado a lado dentro de `/home/ubuntu/structify`:

- `/home/ubuntu/structify/api`: repositório `structify-api`
- `/home/ubuntu/structify/web`: repositório `structify-web`
- `/home/ubuntu/structify/.env`: valores secretos e específicos do ambiente; este arquivo permanece fora do Git

O modelo versionado em `staging.env.example` documenta os nomes das variáveis esperadas. `POSTGRES_USER` e `POSTGRES_PASSWORD` são credenciais administrativas usadas somente pelo serviço do banco. A API usa a conta sem privilégios globais definida por `STRUCTIFY_APP_USER` e `STRUCTIFY_APP_PASSWORD`. CORS deve corresponder exatamente a `https://structify.duckdns.org`.

**Na instância já configurada, não substitua nem recrie o `.env`.** Preserve os valores atuais de `POSTGRES_USER`, `POSTGRES_PASSWORD` e `CORS_ALLOWED_ORIGINS`; acrescente as duas variáveis da API somente depois de criar a conta no banco. Não imprima os valores do arquivo em terminal ou captura de tela.

Em uma instalação nova, copie o modelo para o diretório pai, preencha credenciais próprias e restrinja as permissões:

```bash
cp staging.env.example ../.env
chmod 600 ../.env
```

## Conta da API no PostgreSQL

O usuário `POSTGRES_USER` do contêiner PostgreSQL é superusuário de administração. A API deve conectar como `STRUCTIFY_APP_USER`, que não tem `SUPERUSER`, `CREATEDB`, `CREATEROLE`, `REPLICATION` ou `BYPASSRLS`. A conta da API é proprietária das tabelas da aplicação para que o Flyway possa aplicar migrações; ela não é proprietária do banco.

Em um volume novo, `docker/postgres/init-app-role.sql` cria essa conta e concede `CONNECT` ao banco e `USAGE, CREATE` no schema `public`. O script de inicialização oficial do PostgreSQL roda somente quando o diretório de dados está vazio.

Na instância atual, `structify_app` é administrador e dono do banco. Crie `structify_runtime` uma vez no `psql` conectado como administrador e defina uma senha exclusiva com `\password structify_runtime`:

```sql
CREATE ROLE structify_runtime LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS;
\password structify_runtime
GRANT CONNECT ON DATABASE structify TO structify_runtime;
GRANT USAGE, CREATE ON SCHEMA public TO structify_runtime;
ALTER TABLE public.cenarios OWNER TO structify_runtime;
ALTER TABLE public.contas OWNER TO structify_runtime;
ALTER TABLE public.flyway_schema_history OWNER TO structify_runtime;
ALTER TABLE public.usuarios OWNER TO structify_runtime;
ALTER TABLE public.versoes_cenario OWNER TO structify_runtime;
```

Transfira explicitamente as tabelas da aplicação; não use `REASSIGN OWNED` neste cluster, pois `structify_app` também possui objetos exigidos pelo sistema PostgreSQL. O banco permanece sob o administrador, enquanto as tabelas e futuras migrações pertencem à conta runtime.

Depois acrescente ao `.env` existente, sem substituir as linhas atuais:

```dotenv
STRUCTIFY_APP_USER=structify_runtime
STRUCTIFY_APP_PASSWORD=<a mesma senha definida no psql>
```

A conta runtime pode executar migrações e alterar os objetos que possui. Ela não deve receber privilégios globais de superusuário. Em bancos com dados que precisem ser preservados, faça e teste um backup antes de transferir ownership.

## Autenticação e cota de cálculos

Com `STRUCTIFY_HOSTING_PUBLIC=true`, os endpoints de cálculo exigem uma sessão autenticada e validação CSRF. A interface envia o cookie e o token CSRF nesses pedidos. Cada conta pode fazer até 240 chamadas individuais por janela de inatividade, e até 60 operações de lote por janela; cada lote aceita no máximo 500 análises. As cotas individuais e de lote são separadas por conta. Em ambas, qualquer requisição de cálculo da conta reinicia o período comum: os contadores só zeram depois de 60 segundos sem nenhuma requisição de cálculo. Chamadas recusadas também reiniciam o período e recebem `Retry-After: 60`. A interface agrupa análises de paredes, validações auxiliares e pré-dimensionamentos de pilares em lotes e repete operações recusadas após o prazo informado. Os contadores ficam em memória no processo da API e reiniciam junto com ele. A configuração padrão local mantém as rotas públicas para preservar os testes e o desenvolvimento.

Login também tem limite por origem de 120 pedidos por minuto e por e-mail normalizado: três falhas bloqueiam esse e-mail por dez minutos. Cadastro tem limite de 120 contas por hora e por origem, sem cota global compartilhada. O Caddy substitui `X-Structify-Client-IP` pelo endereço da conexão antes de encaminhar a chamada; a API não usa um valor escolhido pelo navegador.

## Aplicar atualização no servidor

Depois de atualizar os dois repositórios para as revisões desejadas e provisionar a conta runtime, valide a configuração sem imprimi-la (não use a saída detalhada de `compose config`, que pode conter valores interpolados):

```bash
docker compose --env-file ../.env -f compose.staging.yaml config --quiet
docker compose --env-file ../.env -f compose.staging.yaml up -d --build
```

Confira os serviços com:

```bash
docker compose --env-file ../.env -f compose.staging.yaml ps
```

A configuração do Compose não transfere nem cria o `.env`; mantenha esse arquivo fora do Git e com permissões restritas.

## Limites conhecidos

Este arquivo registra a configuração observada em staging. Os limites por conta e por origem descritos acima estão implementados nesta branch, mas ainda não foram implantados no servidor. A política CSP continua em `Report-Only`. O usuário confirmou login, sessão persistente e logout na URL HTTPS antes destas alterações; depois do deploy, valide novamente os cálculos com sessão/CSRF e a origem CORS antes de convidar usuários.
