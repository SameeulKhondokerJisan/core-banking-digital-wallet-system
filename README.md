# Core Banking and Digital Wallet REST API

[![CI](https://github.com/SameeulKhondokerJisan/core-banking-digital-wallet-system/actions/workflows/ci.yml/badge.svg)](https://github.com/SameeulKhondokerJisan/core-banking-digital-wallet-system/actions/workflows/ci.yml)

A Spring Boot REST API for customers, bank accounts, digital wallets, deposits, withdrawals and transfers, with a ledger entry for every movement of money. It is a learning project with no authentication, so it is not meant for real money.

## Features

- Customers, accounts and wallets, with unique account and wallet numbers
- Deposits, withdrawals and transfers that check the balance and write a ledger entry; an account opened with money gets an `OPENING_BALANCE` entry, so the ledger adds up to the balance
- Amounts stored as `BigDecimal` with two decimal places
- Input checks: amounts must be at least 0.01, have at most two decimal places and stay within the `DECIMAL(19,2)` column; text fields have length limits; an `id` sent in a create request is ignored, so it cannot overwrite an existing record; unknown accounts return 404, overdrafts return 422, a transfer to the same account returns 400 and a duplicate account number or e-mail address returns 409. Errors come back in the RFC 9457 problem format (`title`, `status`, `detail`).
- OpenAPI description and Swagger UI
- API tests with MockMvc against an in-memory H2 database, run by GitHub Actions on every push and pull request

## Tech stack

Java 17, Spring Boot 4.2 (Web MVC, Data JPA, Validation), MySQL, Lombok, springdoc-openapi, Maven; H2 and JUnit 5 for tests.

## API

| Method | Path | What it does |
|---|---|---|
| POST | `/customers` | Create a customer |
| GET | `/customers` | List customers |
| POST | `/accounts` | Open an account, with an optional opening balance and customer id |
| GET | `/accounts/{accountNumber}` | Read an account and its balance |
| POST | `/accounts/deposit` | Deposit into an account; returns the account |
| POST | `/accounts/withdraw` | Withdraw from an account; returns the account |
| POST | `/transactions/transfer` | Move money between two accounts; returns the ledger entry |
| GET | `/transactions?account={accountNumber}` | Ledger of one account, newest first |
| POST | `/wallets` | Create a wallet |
| GET | `/wallets/{walletNumber}` | Read a wallet |

Example request bodies:

```text
POST /customers              {"name": "Rahim Uddin", "email": "rahim@example.com", "phone": "01700000000"}
POST /accounts               {"accountNumber": "ACC-1001", "accountType": "SAVINGS", "balance": 500, "customer": {"id": 1}}
POST /accounts/deposit       {"accountNumber": "ACC-1001", "amount": 250.00}
POST /transactions/transfer  {"fromAccount": "ACC-1001", "toAccount": "ACC-1002", "amount": 75.50}
```

## Run it

1. Start MySQL and create the database:

   ```sql
   CREATE DATABASE corebanking;
   ```

2. Set the database credentials, which `application.properties` reads from the environment:

   ```bash
   export DB_USERNAME=root
   export DB_PASSWORD=your_mysql_password
   ```

3. Start the API (the Maven wrapper downloads Maven if needed):

   ```bash
   cd corebanking-system
   ./mvnw spring-boot:run
   ```

The API runs at `http://localhost:8082`. Swagger UI is at `http://localhost:8082/swagger-ui.html`.

## Tests

```bash
cd corebanking-system
./mvnw verify
```

The tests use an in-memory H2 database, so they need no MySQL server. They cover balances after deposits, withdrawals and transfers, the ledger order and opening balances, overdrafts, zero, negative, over-precise and oversized amounts, unknown accounts, transfers to the same account, ids in create requests, field lengths, duplicate account numbers and e-mail addresses, and customer serialisation.

## Project structure

```text
corebanking-system/src/main/java/com/bank/corebanking/
  controller/   REST endpoints
  service/      balance rules and ledger entries
  repository/   Spring Data JPA repositories
  entity/       Customer, Account, Wallet, Transaction
  dto/          request bodies with validation
  exception/    domain exceptions
  config/       GlobalExceptionHandler (problem responses)
```

## Limitations

- No authentication or authorization.
- Wallets can be created and read; moving money into or out of a wallet is not implemented.
- Hibernate creates the schema (`ddl-auto=update`); there are no database migrations.

## License

MIT. See [LICENSE](LICENSE).
