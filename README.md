# Secretaria Backend (Java)

Java/Spring Boot rewrite of [secretaria-backend](https://github.com/fidelis27/secretaria-backend).
The migration is being delivered in reviewed stages; this first stage provides
the application foundation, MariaDB connectivity, compatible SQL migrations,
and the public database health check. Authentication and the business API are
not part of this stage yet.

## Requirements

- Java 17+
- MariaDB 10.6+
- Maven 3.9+

## Local setup

1. Copy `.env.example` to `.env` and replace both example database passwords.
2. Start MariaDB and the API:

   ```sh
   docker compose up --build
   ```

The server listens on port `3333` by default, applies pending migrations at
startup, and exposes `GET /health`. A healthy response is `200`; an unavailable
database returns `503`. The database is persisted in the `mariadb_data` volume.

To run the application directly, start MariaDB separately and provide the
variables from `.env` to the process before running:

```sh
mvn spring-boot:run
```

Run the focused tests and package the application with:

```sh
mvn test
mvn package
```

Database migrations keep the original filenames and `schema_migrations` ledger
so deployments can continue from the Go backend's existing schema. Development
seed migrations are skipped when `APP_ENV=production`.

See the original project for the API contract and remaining migration stages:
https://github.com/fidelis27/secretaria-backend
