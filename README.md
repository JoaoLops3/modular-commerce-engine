# PROJETO — monólito modular (Spring Boot)

Aplicação Java 27 + Maven + Spring Boot 4.2 organizada por pacotes de domínio:

| Domínio | Responsabilidade |
|---------|------------------|
| `inventory` | Estoque e pedidos (reserva atômica / anti venda-dupla) |
| `subscriptions` | Webhooks (HMAC, idempotência, fora de ordem) |
| `support` | Atendimento (classificação + fallback seguro) |
| `shared` | Configuração, erros HTTP, cross-cutting |

## Como rodar local

### Pré-requisitos

- JDK 27 (`JAVA_HOME` apontando para o JDK 27)
- Docker (Postgres via compose e Testcontainers nos testes)
- Maven Wrapper (`./mvnw`)

### Variáveis de ambiente

Copie [`.env.example`](.env.example) e exporte no shell:

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/projeto
export SPRING_DATASOURCE_USERNAME=projeto
export SPRING_DATASOURCE_PASSWORD=projeto
export WEBHOOK_HMAC_SECRET=change-me-to-a-long-random-secret
```

Sem datasource (e sem `WEBHOOK_HMAC_SECRET` fora do profile `test`) o boot **falha cedo**.

### Banco + app (Docker Compose)

```bash
docker compose up --build
```

- API: `http://localhost:8080`
- Postgres: `localhost:5432` (db/user/pass: `projeto`)

### App no host + só o banco no Docker

```bash
docker compose up db -d
export JAVA_HOME="$(/usr/libexec/java_home -v 27)"
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/projeto
export SPRING_DATASOURCE_USERNAME=projeto
export SPRING_DATASOURCE_PASSWORD=projeto
export WEBHOOK_HMAC_SECRET=change-me-to-a-long-random-secret
./mvnw spring-boot:run
```

## Testes e cobertura

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 27)"
./mvnw verify
```

- JUnit + Testcontainers (Postgres 16)
- JaCoCo report em `target/site/jacoco/`
- Gate de **70%** de linhas nos pacotes `inventory`, `subscriptions` e `support` em todo `./mvnw verify`
- Suite de avaliação de suporte (~50 fixtures, offline): `./mvnw test -Dgroups=evaluation -DexcludedGroups=`

## Decisões de arquitetura

1. **Monólito modular em 1 JAR** — fronteiras por pacote (`api` / `domain` / `application` / `infrastructure`), sem multi-módulo Maven no MVP.
2. **PostgreSQL + Flyway** — schema versionado; `ddl-auto=validate` (Hibernate não cria tabelas).
3. **Concorrência de estoque** — `UPDATE ... WHERE stock_quantity >= :qty` atômico (implementação na Etapa 2).
4. **Erros seguros** — `GlobalExceptionHandler` não devolve stack trace ao client.
5. **Segredos** — só via env (`.env.example`); nada hardcoded.

## Estrutura de pacotes

```
org.example.projeto
├── shared/{config,web}
├── inventory/{api,domain,application,infrastructure}
├── subscriptions/{api,domain,application,infrastructure}
└── support/{api,domain,application,infrastructure}
```
# modular-commerce-engine
