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
```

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
  "espessura": 0.13,
  "codigoMaterial": "BLOCO_CERAMICO",
  "aberturas": [
    { "tipo": "PORTA", "largura": 0.80, "altura": 2.10, "quantidade": 1 }
  ]
}
```

## Limitacoes conhecidas

- Uma parede por analise.
- Cada abertura deve caber nas dimensoes da parede; como nao ha posicionamento livre, a soma das larguras considerando as quantidades deve caber no comprimento.
- Resultados preliminares; nao substituem projeto executivo ou verificacao profissional.
- A carga linear cobre apenas combinacoes registradas de alvenaria com 13 cm ou 23 cm.
- Madeira representa tabua e mata-junta, nao light wood frame.
- As estimativas de madeira nao verificam secoes, ligacoes, contraventamento ou resistencia.
