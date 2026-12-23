# Account Service

A Spring Boot REST API for opening bank accounts, depositing funds, and withdrawing funds. The project uses **Domain-Driven Design (DDD)** to model banking rules and applies **Clean Architecture** principles to organize dependencies between HTTP, use cases, the domain, and persistence.

## Run locally

You need **JDK 25**, **PostgreSQL**, and an **OAuth 2.0 provider** that issues JWT access tokens for this API. Use the Gradle Wrapper included in the repository.

Create a development database if you don't already have one. This example uses the local PostgreSQL role `postgres`.

```bash
createdb -h localhost -U postgres account_service
```

| Environment variable | Default | Purpose |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/account_service` | PostgreSQL JDBC URL |
| `DB_USERNAME` | `postgres` | PostgreSQL role used by the service |
| `DB_PASSWORD` | Empty | Role password if required by PostgreSQL |
| `OAUTH2_ISSUER_URI` | Required | The provider's exact issuer URL, as reported in the token's `iss` claim |
| `OAUTH2_JWK_SET_URI` | Discovered from the issuer | Optional URL for the provider's public signing keys |

Set `OAUTH2_ISSUER_URI` and any database settings before starting the service. If you set `OAUTH2_JWK_SET_URI`, use a URL the service can reach from its host or container. Flyway creates the `accounts` and `transactions` tables on a fresh database. Hibernate validates the schema against the JPA mappings. [Application configuration](src/main/resources/application.yml) · [Flyway migrations](src/main/resources/db/migration)

```bash
./gradlew bootRun --args='--server.address=127.0.0.1 --server.port=8081'
```

On Windows, use the Windows Gradle Wrapper.

```powershell
.\gradlew.bat bootRun --args="--server.address=127.0.0.1 --server.port=8081"
```

```bash
curl -fsS http://localhost:8081/api/v1/accounts/health
```

The expected response is `Account service is running!`. The health endpoint is public. Account operations require a JWT access token issued by the configured provider with `account-service` in its `aud` claim. Any authenticated caller with that audience can use the account operations.

To start the API and PostgreSQL in Docker, set the OAuth environment variables in your shell or Compose `.env` file, run `docker compose up --build -d`, and call the API on `http://localhost:8081`.

## Frontend

The React dashboard uses shadcn/ui. Start the account API on port 8081, then run the frontend from the repository root with Node.js 22.12 or newer and pnpm.

```bash
pnpm --dir frontend install --frozen-lockfile
pnpm --dir frontend dev
```

Open the URL printed by Vite. Under **API access**, paste an access token from the API's configured issuer with the `account-service` audience. The token stays in the current tab until you clear it or reload the page.

Use **Open account** to create an account or **Find account** with an existing account UUID. The dashboard displays the last balance available from the account creation response or transaction history. Copy the account ID before closing the tab if you need to find the account later.

The dev server and local preview proxy `/api` to `http://127.0.0.1:8081`. To use a different local API address, set `ACCOUNT_API_TARGET` before starting Vite or add it to `frontend/.env.local`.

```bash
pnpm --dir frontend build
pnpm --dir frontend preview
```

For a deployed frontend, serve `frontend/dist` and forward `/api` to the account service from the same HTTPS origin.

## API

| Operation | Method and path | Request JSON | Success |
| --- | --- | --- | --- |
| Health check | `GET /api/v1/accounts/health` | None | `200 OK` |
| Open an account | `POST /api/v1/accounts` | `{"accountNumber":"KH-1001"}` | `201 Created` |
| Deposit funds | `POST /api/v1/accounts/{accountId}/deposits` | `{"amount":100.00}` | `201 Created` |
| Withdraw funds | `POST /api/v1/accounts/{accountId}/withdrawals` | `{"amount":30.00}` | `201 Created` |
| Transaction history | `GET /api/v1/accounts/{accountId}/transactions` | None | `200 OK` |

Use the `id` returned when you open an account as `{accountId}`. The `accountNumber` must be nonblank, unique, and at most 20 characters. Deposit and withdrawal amounts must be positive and representable to two decimal places without rounding. [AccountController.java](src/main/java/kh/com/banking/account/presentation/controller/AccountController.java) · [Money.java](src/main/java/kh/com/banking/account/domain/valueobject/Money.java)

### Example · Open → deposit → withdraw

Obtain a JWT access token for the `account-service` audience from your configured provider. Set the shell variable `ACCESS_TOKEN` to that token, then open an account using an unused account number. The response contains `id`, `accountNumber`, `balance`, and `status`. A new account starts with a balance of `0.00` and a status of `ACTIVE`.

```bash
curl -fsS -X POST http://localhost:8081/api/v1/accounts \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"accountNumber":"KH-1001"}'
```

Copy the `id` from that response into `ACCOUNT_ID`. Then deposit `100.00` and withdraw `30.00`.

```bash
ACCOUNT_ID='<paste the account UUID here>'

curl -fsS -X POST "http://localhost:8081/api/v1/accounts/${ACCOUNT_ID}/deposits" \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"amount":100.00}'

curl -fsS -X POST "http://localhost:8081/api/v1/accounts/${ACCOUNT_ID}/withdrawals" \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"amount":30.00}'
```

The withdrawal response reports a `WITHDRAWAL` of `30.00`, with `balanceBefore` set to `100.00` and `balanceAfter` set to `70.00`. The response's `id` identifies the transaction, and `accountId` identifies the account.

| Status | Common cases |
| --- | --- |
| `400 Bad Request` | Malformed input or an invalid amount such as `0` or `0.001` |
| `404 Not Found` | No account exists for the supplied UUID |
| `409 Conflict` | Duplicate account number, inactive account, insufficient balance, or a concurrent update to the account |

### View transaction history

Send a GET request to `/api/v1/accounts/{accountId}/transactions?page=0&size=20` with the bearer token. Use the account UUID from the account creation response. The response is an array of deposits and withdrawals, newest first, with amounts, balances, and timestamps. Pages start at zero, and size can be 1 to 100. An existing account without transactions returns `[]`. An unknown account returns `404 Not Found`.

In the [Postman collection](account-service.postman_collection.json), set the local value of `accessToken` to a token from your provider. Run **Create Account** to save its ID automatically. Run **Deposit** and **Withdraw** to add sample transactions, then run **Get Transaction History**. To read an existing account, enter its UUID in the collection’s `accountId` variable and send the history request.


## Project structure

```text
src/main/java/kh/com/banking/account/
├── AccountServiceApplication.java
├── presentation/              HTTP controller and exception handler
├── application/
│   ├── service/               Open, deposit, and withdraw use cases
│   └── dto/                    Request and response records
├── domain/
│   ├── model/                  Account, Transaction, and enums
│   ├── valueobject/            Money
│   ├── repository/             Repository interfaces
│   └── exception/              Business errors
└── infrastructure/persistence/
    ├── entity/                 JPA entities
    ├── mapper/                 Domain ↔ JPA mapping
    └── repository/             Repository implementations and Spring Data JPA
```

- **Presentation** receives HTTP requests and calls the corresponding use case. `GlobalExceptionHandler` maps application errors to HTTP responses. [Presentation](src/main/java/kh/com/banking/account/presentation)
- **Application** loads the account, runs the domain operation, and saves the result. `@Transactional` lets the balance update and the transaction record commit or roll back together. [AccountService.java](src/main/java/kh/com/banking/account/application/service/AccountService.java)
- **Domain** contains the banking rules. For example, `Account.withdraw()` checks that the account is active and has enough funds before updating its balance and returning a `Transaction`. [Account.java](src/main/java/kh/com/banking/account/domain/model/Account.java)
- **Infrastructure** implements the domain repository interfaces and maps `Account` and `Transaction` objects to and from JPA entities. [Persistence](src/main/java/kh/com/banking/account/infrastructure/persistence)

**DDD** puts the withdrawal rules on the `Account` model. **Clean Architecture** shapes the direction of dependencies. `AccountService` depends on the domain's `AccountRepository` interface. `AccountRepositoryImpl` implements that interface using JPA, and Spring supplies the implementation at runtime.

## Tests

```bash
./gradlew test
```

On Windows, run `.\gradlew.bat test`. The test suite uses an in-memory H2 database and can run without the development PostgreSQL server.

- `AccountTest` and `MoneyTest` verify domain rules and monetary calculations.
- `AccountServiceTest` verifies how use cases call the repositories, including that a rejected withdrawal writes no changes.
- `AccountRepositoryTest` verifies JPA mapping, duplicate account numbers, optimistic locking, and rollback when saving a transaction record fails.

[Tests](src/test/java/kh/com/banking/account) · [Test database configuration](src/test/resources/application.yml)
