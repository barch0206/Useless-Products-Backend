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

The cart tables are also managed outside the application. Apply this SQL after creating the
`users` and `products` tables:

```sql
create table public.carts (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null unique references public.users(id) on delete cascade,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table public.cart_items (
  cart_id uuid not null references public.carts(id) on delete cascade,
  product_id text not null,
  quantity integer not null check (quantity > 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  primary key (cart_id, product_id)
);

create index cart_items_product_id_idx on public.cart_items (product_id);
```

For an existing database created with the earlier numeric `product_id` column, convert existing
cart entries before deploying the string-ID application:

```sql
alter table public.cart_items drop constraint if exists cart_items_product_id_fkey;
alter table public.cart_items
  alter column product_id type text using 'product-' || product_id::text;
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

## Cart and checkout

Cart routes require `Authorization: Bearer <accessToken>`. The cart belongs to the JWT subject;
clients do not send a user ID.

- `GET /api/v1/cart` returns the current cart and line totals.
- `PUT /api/v1/cart/items/{itemId}` sets a line quantity (positive integer), creating or
  replacing that line:

  ```json
  { "quantity": 2 }
  ```

- `DELETE /api/v1/cart/items/{itemId}` removes one line; `DELETE /api/v1/cart` clears the cart.
- Cart item IDs are strings. IDs beginning with `product-` use the suffix as the product table ID
  and retain normal stock and pricing behavior. Other IDs are retained as supplied, treated as
  buyable without stock checks, and have no product price or metadata.
- `POST /api/v1/checkout` checks the cart and atomically fulfills each line up to current stock.
  Available stock is decremented; unfulfilled quantities remain in the cart for a later attempt.
  The response contains each requested/fulfilled/unfulfilled quantity and `refundAmountCents` for
  the unfulfilled quantity, plus a total. This endpoint reports refund values for downstream
  payment handling; it does not charge or refund money.

  Example response when 3 of 4 requested units can be fulfilled:

  ```json
  {
    "items": [
      {
        "productId": "product-42",
        "name": "Product name",
        "requestedQuantity": 4,
        "fulfilledQuantity": 3,
        "unfulfilledQuantity": 1,
        "unitPriceCents": 1999,
        "refundAmountCents": 1999
      }
    ],
    "totalRefundAmountCents": 1999
  }
  ```
