# OneTicket Payments

Payments is the Kotlin and Spring Boot microservice responsible for payment-related functionality in OneTicket.

## Layout

- `src/main/kotlin/org/oneticket/payments/api` contains HTTP endpoints, DTOs and conditional response helpers.
- `domain` contains payment and money types.
- `service` contains use cases and the repository port.
- `store` contains the JPA entity and repository adapter. Flyway owns the schema.
- `errors` maps failures to HTTP problem responses.
- `config` contains application configuration and request correlation.

The [OpenAPI draft](docs/payments_api.yaml) is a byte-for-byte copy of the milestone 2 document in OneTicket-Main. It describes the intended API, including future operations. The current implementation exposes payment creation and retrieval at `/api/v1/payments` and `/api/v1/payments/{id}`. PSP processing, refunds and message publishing are not implemented yet. The draft's relative ADR links refer to the central repository's documentation.

The central [agent instructions](../OneTicket-Main/AGENTS.md) link to the project constraints and ADRs.

Run `./gradlew.bat test` on Windows to execute the unit and integration tests. Integration tests require Docker for PostgreSQL Testcontainers.

## Requirements

- JDK 25
- PostgreSQL for local execution, or Docker Compose and the sibling `OneTicket-Main` repository for the container setup

## Configuration

Payments reads its configuration from Spring Boot properties. Environment variables override the local defaults where one is defined.

| Environment variable | Required | Default | Purpose |
| --- | --- | --- | --- |
| `SERVER_PORT` | No | `8082` | HTTP port used by the Payments application. |
| `SPRING_DATASOURCE_URL` | No | `jdbc:postgresql://localhost:5433/payments_db` | JDBC URL of the Payments database. Use the Compose hostname and container port when running in Docker. |
| `SPRING_DATASOURCE_USERNAME` | No | `payments` | PostgreSQL account used by Payments. |
| `SPRING_DATASOURCE_PASSWORD` | Yes | None | Password for the Payments PostgreSQL account. Do not commit this value. |
| `SPRING_RABBITMQ_HOST` | No | `localhost` | RabbitMQ host. Use `rabbitmq` from inside Compose. |
| `SPRING_RABBITMQ_PORT` | No | `5672` | RabbitMQ AMQP port. |
| `SPRING_RABBITMQ_USERNAME` | No | `guest` | RabbitMQ account; Compose supplies the project's configured account. |
| `SPRING_RABBITMQ_PASSWORD` | No | `guest` | RabbitMQ password; Compose reads `RABBITMQ_PASSWORD` from its environment or `.env`, with a development default. |

The central Compose project provisions a dedicated `payments` database and `payments` account in the `payments-db` container. Compose reads `PAYMENTS_DB_PASSWORD` from its environment or `.env` file and supplies a development default when unset. Spring Boot does not load `.env` files automatically. A local `bootRun` needs `SPRING_DATASOURCE_PASSWORD` set in the shell or run configuration.

## Run locally

For a container build, run the following from the sibling `OneTicket-Main` repository:

```powershell
docker compose -f compose.yaml -f compose.local.yaml up --build payments
```

For `bootRun` on the host, provide a reachable PostgreSQL instance. The central Compose file does not publish the database port to the host. The default JDBC URL expects a database named `payments_db` on port 5433. If you publish the central database on that port, override the database name as shown below.

```powershell
$env:SPRING_DATASOURCE_URL = "jdbc:postgresql://localhost:5433/payments"
$env:SPRING_DATASOURCE_PASSWORD = "<password of the payments database>"
./gradlew.bat bootRun
```

RabbitMQ connection properties are available for future messaging. The current service does not publish messages.
