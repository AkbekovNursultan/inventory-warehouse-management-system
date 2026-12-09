# API reference — current auth increment

The API is JSON under `/api`. This page documents the endpoints implemented so far; catalogue, location, and stock-document endpoints will be added with their modules. All errors use `{ "code": "...", "message": "..." }`.

## Authentication

### `POST /api/auth/login`

The only password-based public route. A successful response contains a 15-minute access token and a rotating refresh token. The client sends the access token as `Authorization: Bearer <accessToken>` on protected requests. Passwords are never returned.

Request:

```json
{
  "username": "manager1",
  "password": "user-provided-password"
}
```

Response (`200`):

```json
{
  "accessToken": "<signed-jwt>",
  "refreshToken": "<opaque-random-token>",
  "tokenType": "Bearer",
  "expiresInSeconds": 900
}
```

Invalid credentials return `401` with `INVALID_CREDENTIALS`; the response does not reveal whether a username exists.

### `POST /api/auth/refresh`

Requires the refresh-token credential in the request body. The raw token is compared by hash; on success the old token is revoked and a new access/refresh token pair is returned. Expired, revoked, unknown, or inactive-user tokens return `401`.

```json
{ "refreshToken": "<opaque-random-token>" }
```

The database stores only the SHA-256 hash of a refresh token. The endpoint is `permitAll` at the bearer-JWT layer because an expired access token must still be refreshable; possession of the unguessable refresh token is its authentication. The client should omit an access-token Authorization header when calling refresh.

### `POST /api/auth/logout`

Requires a valid access token and a refresh token in the body. The refresh token is revoked. Response is `204 No Content`.

### `GET /api/auth/me`

Requires a valid access token. Returns the current username and roles, with role membership loaded from PostgreSQL.

## User administration

All user-administration routes require `ADMIN`:

- `GET /api/admin/users` — list user ID, username, active status, and roles; never returns password hashes.
- `POST /api/admin/users` — create a user with role `ADMIN` or `MANAGER`; username is 3–80 characters, password is 12–72 UTF-8 bytes.
- `PATCH /api/admin/users/{userId}/active?active=false` — activate or deactivate a user. The last active administrator cannot be deactivated.
- `PATCH /api/admin/users/{userId}/role?role=MANAGER` — change a user's role. The last active administrator cannot be demoted. Existing refresh tokens are revoked after a role change.

### First administrator

On an empty database, if both `ADMIN_USERNAME` and `ADMIN_PASSWORD` are provided through environment configuration, startup creates one ADMIN account and stores only its password hash. If both are empty, no account is created. If only one is set, startup fails with a configuration error. Once any user exists, bootstrap does not overwrite or recreate accounts. Keep these values private and remove them from deployment configuration after the first successful startup.

## Access rules

- Requests without a valid access token return `401 UNAUTHORIZED` except login and refresh.
- An inactive or deleted account is rejected on the next request even if its access JWT has not expired; deactivation also revokes its refresh tokens.
- Roles are reloaded from PostgreSQL for protected requests; changing a user's role therefore takes effect without waiting for JWT expiry.
- Authenticated users without permission receive `403 FORBIDDEN`.
- `/api/health` is protected under the current all-routes policy. A deployment health probe will be provided separately from public business API routes.

## Error examples

```json
{ "code": "UNAUTHORIZED", "message": "Authentication is required" }
```

```json
{ "code": "FORBIDDEN", "message": "You do not have permission to perform this action" }
```

```json
{ "code": "INVALID_REFRESH_TOKEN", "message": "Refresh token is invalid or expired" }
```
