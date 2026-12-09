# Architecture

## System context

The first deployment serves one small trading business with two storage locations. Administrators manage users and the catalogue; managers record stock movements and view stock. Prices and quantities used in the prototype are synthetic.

```mermaid
flowchart LR
    Admin[Administrator] --> Browser[React + TypeScript SPA]
    Manager[Manager] --> Browser
    Browser -->|HTTPS / JSON| Proxy[Nginx reverse proxy]
    Proxy -->|static files| Browser
    Proxy -->|/api| API[Spring Boot modular monolith]
    API -->|JPA / transactions| DB[(PostgreSQL 16)]
    API -->|Flyway migrations| DB
```

Docker Compose currently starts PostgreSQL and the API. The frontend and Nginx containers are added with the UI and deployment increments. Local HTTP is for development only.

## Container and module design

The application is one layered modular monolith. Modules share one process and database; each module owns its rules and persistence code. Cross-module work goes through application services rather than controller-to-controller calls.

```mermaid
flowchart TB
    UI[React SPA: routes, forms, ru/en messages] --> HTTP[REST controllers and DTOs]
    HTTP --> Auth[auth: login, refresh, users, roles]
    HTTP --> Catalog[catalog: products, units, archive]
    HTTP --> Locations[locations]
    HTTP --> Documents[documents: draft, post, reverse]
    Documents --> Stock[stock: balance, locking, reconciliation]
    Documents --> Alerts[alerts: low stock, order suggestions]
    Documents --> Audit[audit: actor and before/after]
    HTTP --> Pricing[pricing: price history]
    HTTP --> Imports[imports: optional verified PDF rows]
    Auth --> Persistence[Spring Data JPA]
    Catalog --> Persistence
    Locations --> Persistence
    Documents --> Persistence
    Stock --> Persistence
    Alerts --> Persistence
    Audit --> Persistence
    Pricing --> Persistence
    Imports --> Persistence
    Persistence --> DB[(PostgreSQL)]
```

Planned package layout:

```text
kg.iwu.warehouse
├── auth
├── catalog
├── locations
├── stock
├── documents
├── pricing
├── alerts
├── audit
└── imports
```

Keep HTTP, application, domain, and persistence responsibilities separate where the complexity justifies it. Avoid generic abstractions that hide stock rules.

## Main data model

```mermaid
erDiagram
    APP_USER ||--o{ USER_ROLE : has
    APP_ROLE ||--o{ USER_ROLE : grants
    APP_USER ||--o{ STOCK_DOCUMENT : creates
    APP_USER ||--o{ STOCK_DOCUMENT : posts
    STOCK_DOCUMENT ||--|{ DOCUMENT_LINE : contains
    PRODUCT ||--o{ DOCUMENT_LINE : referenced_by
    PRODUCT ||--o{ STOCK_BALANCE : balanced_at
    LOCATION ||--o{ STOCK_BALANCE : stores
    PRODUCT ||--o{ PRICE_ENTRY : priced_by
    PRODUCT ||--o{ STOCK_ALERT : triggers
    APP_USER ||--o{ AUDIT_EVENT : performs
    STOCK_DOCUMENT ||--o| STOCK_DOCUMENT : reversed_by
    APP_USER ||--o{ REFRESH_TOKEN : owns

    APP_USER {
        bigint id PK
        string username UK
        string password_hash
        boolean active
    }
    APP_ROLE {
        bigint id PK
        string name UK
    }
    PRODUCT {
        bigint id PK
        string sku UK
        string name
        string category
        string unit
        decimal min_level
        boolean archived
    }
    LOCATION {
        bigint id PK
        string name UK
        boolean archived
    }
    STOCK_DOCUMENT {
        bigint id PK
        string type
        string status
        bigint source_location_id FK
        bigint destination_location_id FK
        bigint created_by FK
        bigint posted_by FK
        bigint cancels_id FK
        datetime created_at
        datetime posted_at
    }
    DOCUMENT_LINE {
        bigint id PK
        bigint document_id FK
        bigint product_id FK
        decimal quantity
    }
    STOCK_BALANCE {
        bigint product_id PK,FK
        bigint location_id PK,FK
        decimal quantity
        bigint version
    }
    PRICE_ENTRY {
        bigint id PK
        bigint product_id FK
        string price_type
        decimal amount
        string currency
        datetime valid_from
    }
    STOCK_ALERT {
        bigint id PK
        bigint product_id FK
        string status
        decimal suggested_quantity
    }
    AUDIT_EVENT {
        bigint id PK
        bigint actor_id FK
        string action
        string entity_type
        bigint entity_id
        json before_after
        datetime occurred_at
    }
    REFRESH_TOKEN {
        bigint id PK
        bigint user_id FK
        string token_hash
        datetime expires_at
        datetime revoked_at
    }
```

The schema will be refined before migrations are written. Category starts as a product field unless catalogue needs justify a separate table. `(product_id, location_id)` is unique. Decimal quantities support fractional metres; service validation rejects fractional PIECE quantities.

## Stock posting and consistency

Only posting a stock document changes balances. A draft is editable and has no stock effect. Posting is one database transaction: validate the document, lock or create balance rows, apply every line, update alert state, mark the document posted, and write the audit event. Any failure rolls all changes back.

```mermaid
sequenceDiagram
    actor User
    participant UI as React UI
    participant API as Spring API
    participant DB as PostgreSQL
    User->>UI: Confirm receipt draft
    UI->>API: POST /api/documents/{id}/post
    API->>DB: Begin transaction
    API->>DB: Lock document and validate lines
    API->>DB: Atomic insert/upsert balance rows
    API->>DB: Apply quantities and increment versions
    API->>DB: Resolve/open alerts and append audit event
    API->>DB: Mark document POSTED
    API->>DB: Commit
    API-->>UI: Posted document and resulting balances
```

For first receipts, PostgreSQL upsert creates the `(product, location)` balance atomically so simultaneous first receipts do not race to insert. Existing rows use optimistic version checks. Issues cannot make stock negative. Transfers debit and credit both locations in one transaction. Reversal creates an opposite-effect document and preserves the original record.

```text
balance(product, location) = sum of posted document effects for that pair
```

An adjustment records the signed difference between counted and recorded quantity so its effect participates in the same reconciliation sum.

## Authentication and access control

- Passwords are stored as hashes, never in plain text.
- Access tokens live 15 minutes; refresh tokens are stored hashed in PostgreSQL and can be revoked.
- ADMIN and MANAGER permissions are checked server-side on every protected operation.
- Each request checks that the account is active, so deactivation takes effect immediately.
- Deactivation revokes all of the user's refresh tokens.
- Login is public. Refresh requires a valid refresh token; other application routes require an authenticated user.
- On an empty database, an initial ADMIN can be created once from environment-provided username and password; startup never logs or persists the raw password.
- Secrets come from environment configuration and are not committed.

## API and errors

The REST API uses JSON under `/api`. Controllers validate request DTOs and call module application services. Errors use a consistent JSON shape with a stable code, human-readable message, and optional field errors. OpenAPI documents operations, validation, access rules, and responses.

## Technology decisions

| Concern | Choice | Reason |
|---|---|---|
| Backend | Java 21, Spring Boot 3 | Transaction, validation, and security support for stock workflows |
| Database | PostgreSQL 16 | Relational constraints and atomic transactions |
| Schema | Flyway migrations | Reproducible setup and reviewable schema history |
| Frontend | React, TypeScript, Vite | Responsive browser client separated from the API |
| Authentication | Spring Security, short-lived access token and DB-backed refresh token | Server authorization and revocable sessions |
| Deployment | Docker Compose, Nginx, TLS | Small self-hosted deployment |
| CI | GitHub Actions | Repeatable builds and automated checks on pushes and pull requests |

## Open decisions and scope limits

- First-version languages are Russian and English, confirmed by the student on 2026-12-09. Kyrgyz can be added later if time and translations are available.
- Alerts compare total stock across locations with the product minimum, matching FR-12.
- PDF import, CSV export, and Kyrgyz translation are optional follow-up features.
- Accounting, cash-register integration, offline mode, barcode printing, and financial accounting are outside this thesis scope.
