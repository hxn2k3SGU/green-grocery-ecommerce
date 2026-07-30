# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

"Tap Hoa Xanh Online" — a Vietnamese grocery e-commerce platform with a full back-office system. Monorepo with two independent apps:

- **`backend/`** — Spring Boot 3.4 (Java 21) REST API on PostgreSQL
- **`frontend/`** — Next.js 16 (React 19) with App Router, Tailwind CSS 4, Auth.js v5

The UI and all user-facing text are in **Vietnamese**.

## Development Setup

### Prerequisites

- Docker (for PostgreSQL)
- Java 21, Maven (backend)
- Node.js, npm (frontend)

### Start the database

```sh
docker compose up -d
```

PostgreSQL runs on port **5434** (not 5432). Default credentials: `taphoa`/`taphoa`, database `taphoa`.

PgAdmin available with `docker compose --profile tools up -d` at `localhost:5050` (admin@taphoa.local / admin).

### Backend

```sh
cd backend
./mvnw spring-boot:run          # starts on port 8080
./mvnw test                     # run tests
./mvnw test -Dtest=ClassName    # run single test class
```

Environment variables are documented in `backend/.env.example`. Defaults in `application.yml` match docker-compose, so nothing needs to be set for basic local dev. Spring Boot does NOT auto-load `.env` files — set variables in the shell or IDE.

### Frontend

```sh
cd frontend
npm install
npm run dev       # starts on port 3000
npm run build     # production build
npm run lint      # ESLint
```

Copy `frontend/.env.local.example` to `frontend/.env.local` and fill in at minimum `AUTH_SECRET` (run `npx auth secret`).

## Architecture

### Authentication Flow

Authentication is **not a simple JWT exchange** — it spans both apps:

1. Frontend uses **Auth.js v5** (NextAuth) with Credentials and Google providers (`frontend/src/auth.ts`).
2. The Credentials provider calls the backend's `/api/auth/login` to get a backend JWT.
3. For Google login, Auth.js gets a Google ID token, then the `signIn` callback exchanges it with the backend (`POST /api/auth/google`) for a backend JWT.
4. The backend JWT is stored in the NextAuth session/token and passed as `Bearer` token in all subsequent API calls via `apiFetch()` in `frontend/src/lib/api.ts`.
5. A `mustChangePassword` flag flows through the entire chain — backend sets it, NextAuth propagates it, and both the middleware (`frontend/src/proxy.ts`) and backend's `MustChangePasswordFilter` enforce it.

### API Communication

`frontend/src/lib/api.ts` — central `apiFetch<T>()` helper that prepends `NEXT_PUBLIC_API_URL` (default `http://localhost:8080/api`), attaches `Bearer` tokens, and throws typed `ApiError` on failure.

Domain-specific API functions are in `frontend/src/lib/` (products.ts, orders.ts, categories.ts, coupons.ts, users.ts, payments.ts, chat.ts, backoffice.ts).

### Frontend Route Groups

The App Router uses **route groups** to apply different layouts:

- `(shop)` — customer-facing storefront with Header/Footer/ChatWidget
- `(auth)` — minimal layout for auth-related pages (e.g. forced password change)
- `admin/` — back-office with sidebar/topbar, has its own login at `/admin/login`

### Middleware (proxy.ts)

`frontend/src/proxy.ts` is the Next.js middleware (exported as `config` with matcher). It handles:
- Force-redirect to `/change-password` when `mustChangePassword` is set
- Admin route protection with role-based access (STAFF vs MANAGER)
- Protected page redirects for logged-out users

### Role-Based Access (Two-Layer)

Authorization is enforced at **two layers** that must stay in sync:

1. **Backend** (`SecurityConfig.java`) — the source of truth. Uses path-based rules and `@PreAuthorize` annotations.
2. **Frontend middleware** (`proxy.ts`) — UX-only layer for redirects; backend still blocks unauthorized requests with 403.

Three roles: `CUSTOMER`, `STAFF` (POS/inventory/orders), `MANAGER` (everything else in admin).

### State Management

- **Cart**: Zustand with localStorage persistence (`frontend/src/store/cartStore.ts`, key `taphoa-cart`)
- **Auth session**: Auth.js/NextAuth JWT strategy
- **Forms**: react-hook-form + Zod validation (schemas in `frontend/src/lib/validations/`)

### Database Migrations

Flyway migrations in `backend/src/main/resources/db/migration/` with naming convention `V{n}__{description}.sql`. JPA is set to `validate` mode — schema changes must go through Flyway.

### Payments

VNPay integration for online payments. Sandbox by default. Config via `TAPHOA_VNPAY_*` env vars.

### File Uploads

Backend serves uploaded images from the `uploads/` directory at `/uploads/**`. Frontend references them via the backend's public URL.

## Key Conventions

- Backend uses Lombok (`@Data`, `@RequiredArgsConstructor`, etc.) — don't write boilerplate getters/setters.
- Backend packages are organized by **domain** (auth, category, product, order, payment, user, coupon, supplier, employee, chat, upload, mail) with `common`, `config`, and `security` as cross-cutting.
- Frontend path alias: `@/*` maps to `./src/*`.
- Frontend types mirror backend DTOs in `frontend/src/types/index.ts`.
- Tailwind CSS 4 is used (PostCSS plugin, not the older config-file approach).

## Next.js Version Warning

The frontend uses **Next.js 16** which has breaking changes from earlier versions. Before writing Next.js code, read the relevant guide in `frontend/node_modules/next/dist/docs/` and heed deprecation notices.
