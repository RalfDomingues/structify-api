# Structify API

API Spring Boot do Structify para analise preliminar de uma parede residencial em alvenaria ou madeira.

## Requisitos

- Java 21.
- PostgreSQL em execucao.
- Banco e usuario configurados conforme `.env.example`.

## Configuracao

Copie `.env.example` para `.env` e informe os dados locais. O arquivo `.env` nao deve ser versionado.

```properties
DB_URL=jdbc:postgresql://localhost:5432/structify
DB_USERNAME=structify
DB_PASSWORD=senha_local
CORS_ALLOWED_ORIGINS=http://localhost:4200,http://127.0.0.1:4200
```

`CORS_ALLOWED_ORIGINS` aceita uma lista separada por virgulas. Em producao, informe somente as origens que hospedam o frontend.

## Execucao e testes

```powershell
.\mvnw.cmd spring-boot:run
.\mvnw.cmd test
```

A API abre em `http://localhost:8080`. O health check e `GET /api/health`.

## Fluxo principal

- `GET /api/materiais`: lista materiais e sistemas construtivos controlados.
- `POST /api/analises-geometricas`: calcula areas, volume, estimativas e resultados tecnicos preliminares.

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

## Limitacoes conhecidas

- Uma parede por analise.
- As composicoes de alvenaria usam blocos controlados de 9 cm e exigem espessura informada de `0,09 m`.
- Os quantitativos de alvenaria selecionam uma composicao SINAPI por material, faixa de area liquida e existencia de vaos.
- O coeficiente SINAPI de blocos ja incorpora perdas por entulho e transporte; o sistema nao adiciona outro percentual.
- A argamassa controlada usa traco 1:2:8, preparo em betoneira e junta media real de 10 mm.
- Cada abertura deve caber nas dimensoes da parede; como nao ha posicionamento livre, a soma das larguras considerando as quantidades deve caber no comprimento.
- Resultados preliminares; nao substituem projeto executivo ou verificacao profissional.
- A carga linear cobre apenas combinacoes registradas de alvenaria com 13 cm ou 23 cm.
- Madeira representa tabua e mata-junta, nao light wood frame.
- As estimativas de madeira nao verificam secoes, ligacoes, contraventamento ou resistencia.
