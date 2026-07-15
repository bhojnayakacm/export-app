# ExportApp — Workspace Guide

Direct-from-manufacturer B2B platform for quartz, tiles and natural stone.
Fabricators buy at source prices; ~5% of them are designated **serving
fabricators** (delivery partners) who handle final-mile delivery at ~15% margin
and replenish stock via **Letter-of-Credit (LC)** orders. Business model, domain
rules and data conventions live in **`docs/architecture.md`** — read it before
designing any feature. "ExportApp" is a working title.

## Architecture (decided 2026-07, Step 1)

| Layer     | Choice                                                                | Why                                                                                  |
| --------- | --------------------------------------------------------------------- | ------------------------------------------------------------------------------------ |
| Frontend  | Next.js 16 (App Router, RSC, React Compiler) · TypeScript · Tailwind 4 | Server-first rendering keeps the heavy catalog fast; compiler removes memo busywork |
| UI kit    | shadcn/ui (`base-nova` preset, Base UI primitives, Lucide, Geist)      | Owned components, accessible primitives, themable via CSS variables                 |
| Animation | `motion` v12 via `LazyMotion` (strict) + `m.*`                         | Full animation power at a fraction of the bundle                                    |
| Data/UI   | TanStack Query v5 (server state) · TanStack Virtual (big lists)        | Cache discipline + smooth massive-catalog rendering                                 |
| Backend   | Java 21 · Spring Boot **4.0.x** · modular monolith · virtual threads   | 3.5 line left OSS support 2026-06; blocking JDBC now scales without reactive        |
| Database  | PostgreSQL 17 · Flyway · `pg_trgm`/`citext`                            | Single source of truth; trigram search covers catalog until metrics say otherwise   |
| Contract  | springdoc OpenAPI → `openapi-typescript`                               | `/v3/api-docs` is the contract of record; frontend types are generated, not written |

## Workspace

```
frontend/   Next.js app (src/app routes, src/components, src/lib)
backend/    Spring Boot API (com.exportapp.api.{catalog,identity,orders,partners,ledger,logistics,common,config})
infra/      docker-compose.yml → PostgreSQL 17 on :5432 (db/user exportapp, dev password exportapp_dev)
docs/       architecture.md — business model & domain reference
```

## Commands

| Task                        | Command                                                             |
| --------------------------- | ------------------------------------------------------------------- |
| Database up / down          | `docker compose -f infra/docker-compose.yml up -d` / `down`         |
| API dev server (:8080)      | `cd backend && mvnw.cmd spring-boot:run` (POSIX: `./mvnw`)           |
| Backend tests (needs Docker)| `cd backend && mvnw.cmd test` — Testcontainers boots real Postgres  |
| Frontend dev (:3000)        | `cd frontend && npm run dev`                                         |
| Frontend verify             | `npm run lint && npm run typecheck && npm run build`                 |
| Format                      | `npm run format` (Prettier + Tailwind class sorting)                 |
| Regenerate API types        | `npm run gen:api` (backend must be running) → `src/lib/api-types.gen.ts` |
| API docs (dev only)         | http://localhost:8080/swagger-ui.html                                |

Env vars (defaults suit local dev): backend `DB_URL`, `DB_USERNAME`,
`DB_PASSWORD`, `DB_POOL_SIZE`, `SERVER_PORT`, `CORS_ALLOWED_ORIGINS`; frontend
`NEXT_PUBLIC_API_BASE_URL` (see `frontend/.env.example`).

## UI/UX performance boundaries — STRICT, non-negotiable

Premium feel must never cost layout stability or responsiveness. Treat
violations as build-breaking, not stylistic.

1. **Animate `transform` and `opacity` only.** Never animate width, height,
   top/left, margin or padding — nothing that triggers layout.
2. **All Motion code uses `m.*` from `motion/react`** inside the app-wide
   `LazyMotion` (strict mode throws on full `motion.*`). Never import
   `framer-motion`. Shared entrances live in `src/components/motion/primitives.tsx`.
3. **CSS for micro-interactions, Motion for orchestration.** Hover, focus and
   pressed states are Tailwind `transition-*` utilities; Motion is reserved for
   entrances, presence, shared-layout and gesture-driven sequences.
4. **Reduced motion is law.** `MotionConfig reducedMotion="user"` is global —
   decorative animation must degrade to nothing, never re-enable it locally.
5. **CLS ≈ 0.** Every image through `next/image` with explicit size or `fill`;
   skeletons match final dimensions exactly; fonts only via `next/font`
   (Geist is configured); nothing above the fold may pop in late.
6. **Timing discipline:** UI feedback 150–350 ms; entrances ≤ 500 ms; easing
   curves from the primitives file; animation must never block input.
7. **Server Components by default.** `"use client"` only at interactive leaves;
   fetch on the server where possible.
8. **Server state lives in TanStack Query or RSC** — never mirrored into global
   client stores.
9. **Bundle budget: ≤ 200 KB gzipped first-load JS per route.** Heavy deps
   (charts, 3D, lottie, rich editors) need explicit approval and `next/dynamic`.
10. **Catalog-scale lists virtualize** (`@tanstack/react-virtual` beyond ~100
    rows) and paginate server-side.
11. **Web Vitals budgets on mid-range hardware:** LCP < 2.0 s, INP < 200 ms,
    CLS < 0.1.
12. **Design tokens only:** colors/radii come from the CSS variables in
    `globals.css` — no hardcoded hex values in components.

## Backend conventions

- **Modular monolith:** modules may depend on `common`, never on each other's
  internals; cross-module calls go through public services. Each package's
  `package-info.java` states its charter.
- Plain Java 21: records for DTOs/config properties, constructor injection,
  no Lombok. Indentation: tabs (matches generated code).
- **Flyway owns the schema** (`V<N>__description.sql`, snake_case,
  `timestamptz` UTC); `ddl-auto=validate`. Money `numeric(14,2)` + ISO-4217
  code; dimensions stored in **millimetres**, inches derived at presentation
  (1 in = 25.4 mm). LC balances derive from immutable double-entry postings.
- APIs versioned under `/api/v1`; errors are RFC 9457 problem details; new
  endpoints ship with springdoc annotations and Testcontainers-backed tests.
- Security: everything is authenticated by default (`SecurityConfig` allowlist
  covers only ping/health/docs). Production profile must set
  `springdoc.api-docs.enabled=false` and `springdoc.swagger-ui.enabled=false`.

## Frontend conventions

- Feature code in `src/features/<domain>/` (components/hooks/api per feature);
  shared primitives in `src/components/`; shadcn components in
  `src/components/ui` are owned code — edit deliberately, keep tokens intact.
- `frontend/AGENTS.md` warns: Next 16 differs from training data — check
  `node_modules/next/dist/docs/` before using unfamiliar APIs.
- Never hand-write API response types; regenerate with `npm run gen:api`.

## Definition of done

Frontend: `npm run lint && npm run typecheck && npm run build`.
Backend: `mvnw.cmd test` (Docker running).
Both must pass before any task is called complete; keep `docs/architecture.md`
current when domain rules change.
