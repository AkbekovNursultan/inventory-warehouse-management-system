# Inventory and Warehouse Management System

A full-stack inventory system for small businesses. The first target is the proposal's case business: a small electrical-goods trader with two storage locations in Bishkek. Prices and quantities used in development are synthetic.

## Current milestone

The repository foundation is in place: a Spring Boot API, PostgreSQL database, Flyway migration, and a health endpoint. The first prototype adds login and roles, a product catalogue, locations, and one stock document flow. The interface language pair is Russian and English.

## Folder layout

```text
backend/                 Spring Boot API and database migrations
deploy/                  Local Docker Compose and environment example
docs/                    Architecture, traceability, and AI work log
.github/workflows/       Continuous integration
```

## Run locally

Requirements: Docker Desktop with Compose. The backend runs in a container, so a local Java or Maven installation is not needed.

1. Copy `deploy/.env.example` to `deploy/.env` (the example values are for local development only). Set a private `ADMIN_USERNAME` and `ADMIN_PASSWORD` there before the first launch to create the initial administrator; the password is hashed and is never written to the repository.
2. From the repository root run `docker compose --env-file deploy/.env -f deploy/docker-compose.yml up --build`.
3. The API listens on `http://localhost:8080`. Routes require a bearer access token except login and refresh. See [docs/api.md](docs/api.md) for the current authentication endpoints. PostgreSQL is available on `localhost:5432` for local tools.

Stop the services with `docker compose --env-file deploy/.env -f deploy/docker-compose.yml down`. Add `-v` only when you intentionally want to erase the local database volume.

## Test and CI

The backend is built with Maven. Run its checks in a Maven environment with `mvn -f backend/pom.xml verify`. GitHub Actions runs the same Maven lifecycle on pushes and pull requests.

## Architecture and scope

See [docs/requirements.md](docs/requirements.md) for acceptance criteria, [docs/architecture.md](docs/architecture.md) for diagrams and design, [docs/api.md](docs/api.md) for the API, [docs/traceability.md](docs/traceability.md) for the requirements map, and [docs/decisions](docs/decisions) for architecture decisions. The planned stack is Java 21, Spring Boot 3, PostgreSQL, Flyway, React/TypeScript, and Docker Compose.
