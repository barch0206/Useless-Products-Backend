# Useless-Products-Backend
Server that manages the workload of useless products website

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

Example request bodies:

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
