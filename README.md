# Secretaria Backend (Java)

Java/Spring Boot rewrite of [secretaria-backend](https://github.com/fidelis27/secretaria-backend).
This is the Java/Spring Boot port of the original API. It provides MariaDB
connectivity and migrations, Supabase OIDC authentication bound to local users,
institution/student/enrollment/group/user routes, audit events and WebSocket
delivery, request metrics, rate limiting, and operational security headers.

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
database returns `503`. All other routes require a valid Supabase access token
in `Authorization: Bearer <token>` and an active pre-provisioned local user
matched by token subject or first-login email. Set `OIDC_ISSUER` in `.env` to
your Supabase issuer URL, including `/auth/v1`. The database is persisted in
the `mariadb_data` volume.

## Implemented routes

- `GET /institutions`: superadmins see all institutions; other users see only
  institutions associated with one of their groups.
- `POST /institutions`: superadmin only. Accepts `{"name":"...","cnpj":"..."}`.
- `GET /users` and `POST /users`: superadmin only.
- `PATCH /users/{userId}`: superadmin-only name/status updates.
- `GET /groups` and `POST /groups`: scoped lists and superadmin creation.
- `GET/POST/PATCH/DELETE /groups/{groupId}/members`: group membership management.
- `GET /groups/{groupId}/candidates`: active users not yet in the group.
- `GET /events/history`: newest persisted domain events, scoped by institution.
- `GET /events`: WebSocket stream for scoped domain events. Send the Supabase
  access token in the `bearer.<token>` WebSocket subprotocol.
- `GET /students` and `POST /students`: scoped lists and institution-admin creation.
- `GET /enrollments` and `POST /enrollments`: scoped lists and institution-admin creation.
- `POST /students/{studentId}/enrollments/{enrollmentId}/transfer`: transfer between institutions.
- `POST /students/{studentId}/enrollments/{enrollmentId}/suspend`: suspend an active enrollment.
- `POST /students/{studentId}/enrollments/{enrollmentId}/reopen`: reopen a suspended enrollment.

In development, CORS allows loopback origins. In production, set
`CORS_ORIGINS` to a comma-separated allowlist of frontend origins.
`/metrics` is restricted to superadmins and exposes request counters.
`POST`, `PATCH`, `DELETE`, and `/events` use a per-user/IP token bucket;
the default capacity is 120 requests per minute.
Writes publish domain events where supported: institution, student, enrollment,
user, group and membership mutations use the same best-effort publication path.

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

The HTTP/WebSocket contract is documented in `docs/openapi.yaml`. Configuration
variables are listed in `.env.example`.

See the original project for API reference and architecture:
https://github.com/fidelis27/secretaria-backend
