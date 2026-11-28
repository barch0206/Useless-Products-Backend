# Useless-Products-Backend
Server that manages the workload of useless products website

## Run locally

Install Java 17 or newer and Maven, then set the required environment variables in the terminal
where you will start the app. Use the JDBC URL and credentials for your Supabase Postgres database;
the schema, including the auth tables below, must already exist.

```bash
export SPRING_DATASOURCE_URL='jdbc:postgresql://<host>:5432/postgres?sslmode=require'
export SPRING_DATASOURCE_USERNAME='<database-user>'
export SPRING_DATASOURCE_PASSWORD='<database-password>'
export APP_ALLOWED_ORIGINS='http://localhost:3000'
export AUTH_JWT_SECRET="$(openssl rand -base64 48)"
mvn spring-boot:run
```

Keep the generated JWT secret stable between runs and do not commit it. Maven does not load `.env`
files automatically; export the variables in your shell first. The server listens on port `8080`
by default. Check that it started with `curl http://localhost:8080/api/v1/health`, then stop it
with Ctrl+C.

## Product catalog

The read-only catalog API returns `id`, `slug`, `name`, `shortTagline`, `description`, `category`,
`basePriceCents`, `codeSnippet`, `severityDefault`, `stockQuantity`, `isActive`, `isFeatured`,
`createdAt`, and `updatedAt`. List, random, search, and exhibit routes keep their existing paths;
`GET /api/v1/products/{slug}` returns one active product. The list route accepts optional exact
`category` and `featured` filters. Catalog listing, search, random selection, and slug lookup omit
inactive products. `excludeId` on the random route is a BIGINT.

The product table is managed outside the application (`spring.jpa.hibernate.ddl-auto=none`).
Product and authentication controller tests use mocked services and do not connect to a database.

## Authentication

The service provides custom authentication at `/register`, `/login`, `/me`, `/refresh`, and `/logout`.
`/register` returns 201; `/login` and `/refresh` return 200. Registration and login return a
short-lived JWT access token and an opaque refresh token. Send the access token as
`Authorization: Bearer <accessToken>` to `/me`. Send the refresh token in JSON to `/refresh` to
rotate it, or to `/logout` to revoke its session (204). Passwords are stored as Argon2id hashes;
refresh tokens are stored as SHA-256 hashes.

The database must have the `public.users` and `public.auth_sessions` tables with the columns below:

```sql
create table public.users (
  id uuid primary key default gen_random_uuid(),
  email text not null,
  password_hash text not null,
  display_name text,
  email_verified_at timestamptz,
  disabled_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create unique index users_email_lower_unique on public.users (lower(email));

create table public.auth_sessions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.users(id) on delete cascade,
  refresh_token_hash text not null unique,
  expires_at timestamptz not null,
  revoked_at timestamptz,
  created_at timestamptz not null default now(),
  last_used_at timestamptz
);
create index auth_sessions_user_id_idx on public.auth_sessions (user_id);
```

Set `AUTH_JWT_SECRET` to a cryptographically random secret of at least 32 bytes. Keep it private
and configure database permissions/RLS so clients cannot directly read or modify these tables;
the backend should connect with appropriately restricted credentials.

`POST /register`:
```json
{ "email": "person@example.com", "password": "a-long-password", "displayName": "Person" }
```

`POST /login`:
```json
{ "email": "person@example.com", "password": "a-long-password" }
```

`POST /refresh` and `POST /logout`:
```json
{ "refreshToken": "<refresh-token>" }
```
