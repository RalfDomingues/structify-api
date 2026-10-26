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
LOCAL_PROFILES_ENABLED=true
```

`CORS_ALLOWED_ORIGINS` aceita uma lista separada por vírgulas. Em produção, informe somente as origens que hospedam o frontend.

`LOCAL_PROFILES_ENABLED=true` libera as rotas locais sem senha para perfis (`GET/POST /api/perfis-locais`, `PUT /api/perfis-locais/{id}`) e projetos (`GET/POST /api/perfis-locais/{id}/projetos`, `PUT/POST /api/perfis-locais/{id}/projetos/{projetoId}`). Salvar cria uma versão imutável em `POST /api/perfis-locais/{perfilId}/projetos/{projetoId}/versoes`; a versão atual é carregada por `GET .../versoes/atual`. Mantenha `false` em qualquer servidor compartilhado: selecionar um perfil não autentica o usuário nem protege seus dados.

## Execução e testes

```powershell
.\mvnw.cmd spring-boot:run
.\mvnw.cmd test
```

Os cenários HTTP completos rodam separadamente com `.\mvnw.cmd -Papi-e2e test`, mesmo com a API parada. Para executar ambas as suítes e conferir o limite de cobertura, use `.\mvnw.cmd -Papi-completo verify`. Os testes iniciam uma instância temporária em porta aleatória e usam H2 em memória, sem tocar no PostgreSQL local. Consulte [a organização e os pré-requisitos dos testes de API](src/test/api-e2e/README.md).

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
