# Structify API

API Spring Boot do Structify para análise preliminar de uma parede residencial em alvenaria ou madeira.

## Requisitos

- Java 21.
- PostgreSQL em execução.
- Banco e usuário configurados conforme `.env.example`.

## Configuração

Copie `.env.example` para `.env` e informe os dados locais. O arquivo `.env` não deve ser versionado.

```properties
DB_URL=jdbc:postgresql://localhost:5432/structify
DB_USERNAME=structify
DB_PASSWORD=senha_local
CORS_ALLOWED_ORIGINS=http://localhost:4200,http://127.0.0.1:4200
LOCAL_PROFILES_ENABLED=false
SESSION_COOKIE_SECURE=false
SESSION_COOKIE_SAME_SITE=lax
```

`CORS_ALLOWED_ORIGINS` aceita uma lista separada por vírgulas. Em produção, informe somente as origens que hospedam o frontend.

Contas novas usam `POST /api/autenticacao/cadastro`, `POST /api/autenticacao/login`, `GET /api/autenticacao/sessao`, `POST /api/autenticacao/logout` e `PUT /api/autenticacao/senha`. Projetos e versões da conta ficam em `/api/projetos`; o proprietário é sempre a identidade da sessão, sem ID de perfil na rota. O navegador obtém o CSRF por `GET /api/autenticacao/csrf` e envia `X-XSRF-TOKEN` nas operações de escrita. A sessão expira após 30 minutos de inatividade. A senha deve ter pelo menos 12 caracteres e não exceder 72 bytes em UTF-8, limite do BCrypt usado pela aplicação.

O cookie de sessão é `HttpOnly`; `SESSION_COOKIE_SECURE=true` é o padrão para HTTPS. Defina `false` somente no desenvolvimento HTTP local. `SESSION_COOKIE_SAME_SITE=lax` atende origens no mesmo site; para frontend e API em sites diferentes sob HTTPS, configure `none` e valide cookies e CORS no navegador. `CORS_ALLOWED_ORIGINS` deve conter somente origens explícitas.

Após três falhas de login para o mesmo e-mail normalizado dentro de uma janela de 15 minutos, novas tentativas são bloqueadas por 10 minutos e recebem `429` com `Retry-After`. O contador vive na memória do processo e não usa `X-Forwarded-For`; essa configuração atende uma instância única para demonstração, mas não compartilha limites entre réplicas e reinicia junto com a API. Como o bloqueio por conta pode ser abusado para impedir o próprio titular de entrar, antes de expor a aplicação publicamente avalie também limites por origem de rede no proxy confiável e monitoramento; não confie diretamente em cabeçalhos encaminhados. Antes de escalar, troque o contador por armazenamento compartilhado.

`LOCAL_PROFILES_ENABLED=true` libera as rotas sem senha de perfis e projetos somente com o perfil Spring `local` (ou `test` durante testes), por exemplo `SPRING_PROFILES_ACTIVE=local` na máquina de desenvolvimento. Nunca ative o perfil `local` nem perfis sem senha em instalação pública. Os perfis e cenários anteriores permanecem no banco, mas não são associados automaticamente a contas; uma migração de propriedade exigirá regra de identificação verificada.

### Antes de hospedar

- Use HTTPS na URL pública e mantenha `SESSION_COOKIE_SECURE=true`; o `.env.example` define `false` apenas para desenvolvimento HTTP local. Use `SameSite=Lax` quando frontend e API forem same-site; domínios realmente cross-site podem exigir `SameSite=None; Secure` e uma validação real no navegador.
- Configure `CORS_ALLOWED_ORIGINS` com as origens públicas exatas do frontend. Não use origem curinga com credenciais.
- Mantenha `.env` e credenciais fora do Git; use segredo forte e exclusivo para a conta de banco da aplicação. Restrinja o PostgreSQL à rede privada da aplicação e conceda ao usuário do banco somente os privilégios necessários.
- Não ative `LOCAL_PROFILES_ENABLED` nem o perfil `local`. Restrinja portas administrativas e do banco; exponha apenas o necessário pelo provedor.
- O limite de login atual é process-local e pode ser abusado para bloquear temporariamente uma conta-alvo. A configuração do proxy/IP e limites no ponto de entrada precisam ser definidos com o provedor antes de acesso público; não aceite `X-Forwarded-For` diretamente. Réplicas exigem contador compartilhado.
- Configure limite de tamanho e taxa de requisições no proxy para cadastro e rotas públicas de cálculo. Defina os cabeçalhos de segurança da aplicação estática, incluindo uma CSP compatível com a interface. Essas regras dependem do provedor de hospedagem.

## Execução e testes

```powershell
.\mvnw.cmd spring-boot:run
.\mvnw.cmd test
```

Os cenários HTTP completos rodam separadamente com `.\mvnw.cmd -Papi-e2e test`, mesmo com a API parada. Para executar ambas as suítes e conferir o limite de cobertura, use `.\mvnw.cmd -Papi-completo verify`. Os testes iniciam uma instância temporária em porta aleatória e usam H2 em memória, sem tocar no PostgreSQL local. Consulte [a organização e os pré-requisitos dos testes de API](src/test/api-e2e/README.md).

Três verificações de segurança são opt-in e não fazem parte do conjunto padrão: evidências controladas (`structify.provas`), concorrência (`structify.concorrencia`) e benchmark (`structify.benchmark`). São propriedades da JVM de testes, não configurações requeridas pela aplicação nem variáveis de `.env`. Execute uma de cada vez, por exemplo `.\mvnw.cmd test -Dstructify.provas=true`; os demais testes seguem desativados. Concorrência e benchmark geram medições locais e não representam teste de carga de produção.

A API abre em `http://localhost:8080`. O health check é `GET /api/health`.

## Fluxo principal

- `GET /api/materiais`: lista materiais e sistemas construtivos controlados.
- `POST /api/analises-geometricas`: calcula áreas, volume, estimativas e resultados técnicos preliminares.

```json
{
  "comprimento": 4.00,
  "altura": 3.00,
  "espessura": 0.09,
  "codigoMaterial": "BLOCO_CERAMICO",
  "aberturas": [
    { "tipo": "PORTA", "largura": 0.80, "altura": 2.10, "quantidade": 1 }
  ]
}
```

## Limitações conhecidas

- Cada requisição de análise geométrica calcula uma parede. A interface pode enviar várias requisições e consolidar os resultados para apresentar um conjunto; essa consolidação não representa análise global da estrutura.
- As composições de alvenaria usam blocos controlados de 9 cm e exigem espessura informada de `0,09 m`.
- Os quantitativos de alvenaria selecionam uma composição SINAPI por material, faixa de área líquida e existência de vãos.
- O coeficiente SINAPI de blocos já incorpora perdas por entulho e transporte; o sistema não adiciona outro percentual.
- A argamassa controlada usa traço 1:2:8, preparo em betoneira e junta média real de 10 mm.
- Cada abertura deve caber nas dimensões da parede; como não há posicionamento livre, a soma das larguras considerando as quantidades deve caber no comprimento.
- Resultados preliminares; não substituem projeto executivo ou verificação profissional.
- A ação linear usa pesos por área da ABNT NBR 6120:2019 para espessuras discretas de alvenaria não estrutural. Correspondências exatas são preferidas; nos demais casos usa a referência mais próxima, limitando valores externos à menor ou maior espessura disponível e sem interpolar coeficientes.
- Cada resultado técnico informa código, versão, aplicabilidade, interpretação, fonte histórica, referências atuais relacionadas e limitações. As referências atuais não validam automaticamente os coeficientes históricos.
- Madeira representa a variante controlada de tábua e mata-junta do norte do Paraná, com tábuas de 22 cm e mata-juntas de 6 cm; não representa Light Wood Frame.
- O espaçamento de 0,60 m entre esteios e a perda de 10% são hipóteses preliminares ainda sujeitas à validação técnica.
- Portas e janelas descontam fechamento e trechos de mata-juntas e acrescentam caibros de enquadramento; os quadros principais não são descontados.
- As estimativas de madeira não verificam seções, ligações, contraventamento, estabilidade ou resistência.
