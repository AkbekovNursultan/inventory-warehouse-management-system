# Starting architecture

## Context

The system is a single-business inventory application for a small trader with a home warehouse and a market container. Users access a browser client; the server owns validation and stock rules; PostgreSQL is the source of truth.

## First milestone

```text
Browser / API client -> Spring Boot API -> PostgreSQL 16
                                         Flyway migrations
```

The backend is a modular monolith. Planned modules are auth, catalog, locations, stock, documents, pricing, alerts, audit, and imports. The initial code only contains the application entry point and health route. Docker Compose starts PostgreSQL and the API for local development.

## Data and integrity direction

The first migration creates users, roles, and their many-to-many link. Future schema changes use Flyway migrations. Hibernate validates the schema and does not create or alter tables. Stock will be represented by posted documents and derived balances; direct quantity edits are excluded by the domain rules.

## Decisions to refine as the prototype grows

- Keep one Spring Boot deployment and one PostgreSQL database to make stock posting transactional and deployment manageable.
- Use one Flyway migration stream as the reproducible schema history.
- Keep secrets in environment configuration; the committed environment file is an example only.
