# ADR-001: Use a modular monolith

- **Status:** Accepted for the first version
- **Date:** 2026-12-09

## Context

The first user is a small business with a few users, two locations, and a shared stock database. Posting a multi-line document must update balances and related records atomically. Separate services would add deployment and network complexity without a present scaling need.

## Decision

Build one Spring Boot application organized into domain modules, with one PostgreSQL database. Keep API, application, domain, and persistence responsibilities separate. Document module ownership so a future split remains possible if scale requires it.

## Consequences

- Posting can use one database transaction across document lines, balances, alerts, and audit.
- Local deployment and integration checks need fewer services.
- Modules must not reach into one another's persistence internals.
- Independent scaling of modules is not available in this version.

## Alternatives considered

- **Microservices:** rejected for current scale because deployment, authentication, and distributed transactions add complexity.
- **One unstructured package:** rejected because stock, auth, audit, and pricing would be harder to explain and change independently.
