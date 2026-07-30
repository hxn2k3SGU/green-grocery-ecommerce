# Repository Guidelines

## Project Structure & Module Organization

- `backend/`: Java 21 Spring Boot API. Feature packages live under `src/main/java/com/taphoa/shop/` (for example, `auth`, `product`, and `order`). Configuration and versioned Flyway migrations are in `src/main/resources/`.
- `backend/src/test/`: backend tests mirroring the main Java package structure.
- `frontend/`: Next.js 16 App Router application written in TypeScript. Routes are under `src/app/`, reusable UI under `src/components/`, API helpers under `src/lib/`, and static files under `public/`.
- `docker-compose.yml`: local PostgreSQL and optional pgAdmin services.

Do not commit generated output such as `backend/target/`, `frontend/.next/`, or `frontend/tsconfig.tsbuildinfo`.

## Build, Test, and Development Commands

```bash
docker compose up -d postgres
```

Run the backend from `backend/`:

```bash
./mvnw spring-boot:run       # API at localhost:8080
./mvnw test                  # run the JUnit/Spring test suite
./mvnw clean package         # build the production JAR
```

Run the frontend from `frontend/`:

```bash
npm install                  # install locked dependencies
npm run dev                  # UI at localhost:3000
npm run lint                 # run ESLint
npm run build                # production build and type checks
```

## Coding Style & Naming Conventions

Use four-space indentation for Java and two spaces for TypeScript/TSX. Java types use `PascalCase`, members use `camelCase`, and packages remain lowercase. Keep backend code grouped by feature, with descriptive suffixes such as `Controller`, `Service`, `Repository`, `Request`, and `Response`. React components use `PascalCase`; hooks start with `use`; route folder names remain lowercase. Follow the existing double-quote and semicolon style in TypeScript, and run ESLint before submitting changes.

## Testing Guidelines

Backend tests use JUnit 5 through `spring-boot-starter-test`; name test classes `*Tests.java` and place them in the corresponding package under `backend/src/test/java`. Add focused service/controller tests for changed behavior and regression tests for bug fixes. The frontend currently has no dedicated test script, so `npm run lint` and `npm run build` are required validation for UI changes.

## Commit & Pull Request Guidelines

Git history is unavailable in this checkout. Use concise, imperative commits with an optional scope, for example `feat(frontend): add coupon validation` or `fix(backend): reject expired tokens`. Keep commits focused. Pull requests should explain the behavior change, list validation commands, link relevant issues, note migrations or configuration changes, and include screenshots for visible UI updates.

## Security & Configuration

Never commit secrets or populated environment files. Use `backend/.env.example` and frontend `.env.local` as configuration references. Spring Boot does not automatically load `.env`; export values in the shell or configure them in the IDE.
