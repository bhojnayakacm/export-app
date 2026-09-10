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
infra/      docker-compose.yml → PostgreSQL 17 on host port :5433 (db/user exportapp, dev password exportapp_dev)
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
| Seed demo catalog + orgs    | `node infra/seed-dev-catalog.mjs` (backend running; idempotent)      |
| API docs (dev only)         | http://localhost:8080/swagger-ui.html                                |

Env vars (defaults suit local dev): backend `DB_URL`, `DB_USERNAME`,
`DB_PASSWORD`, `DB_POOL_SIZE`, `SERVER_PORT`, `CORS_ALLOWED_ORIGINS`,
`JWT_SECRET` (base64, ≥ 32 bytes — dev default inline, prod MUST override),
`JWT_TTL`; frontend `NEXT_PUBLIC_API_BASE_URL` (see `frontend/.env.example`).

## Auth & tenancy (implemented)

- B2B multi-tenant: `organizations` (type EXPORTER / STANDARD_FABRICATOR /
  DELIVERY_PARTNER; status PENDING → APPROVED/REJECTED) → `users` (role
  ORG_ADMIN / PURCHASING_AGENT). Details: `docs/architecture.md` §2/§7.
- Stateless HS256 JWT (Spring OAuth2 resource server). Claims `uid`, `org`,
  `role`, `org_type` are the ONLY source of tenant identity — every business
  query must filter by the token's `org` (`AuthenticatedPrincipal.from(jwt)`),
  never by a client-sent organization id. Authorities: `ROLE_*`, `ORG_TYPE_*`.
- Frontend: server actions (`src/features/auth/actions.ts`) call the API and
  store the JWT in the HTTP-only cookie `exportapp_session`; read it with
  `getSession()` (`src/lib/session.ts`, server-only) and forward as Bearer.
  Never expose the token to client JS, never store it in localStorage.
- Public API surface: register-company, login, ping, health, docs. Everything
  else is 401 by default.
- **Bootstrap:** the EXPORTER org + first admin are created at startup when
  absent (`IdentityBootstrap`; `app.bootstrap.*`). Dev credentials:
  `admin@exportapp.local` / `exportapp-admin-dev-1` — production must set
  `BOOTSTRAP_ADMIN_PASSWORD`. Admin endpoints (`/api/v1/admin/**`) require the
  `ORG_TYPE_EXPORTER` authority via `@PreAuthorize`.

## Catalog & pricing (implemented — schema reasoning)

- **Variants are rigid typed columns, NOT EAV/JSONB** (deliberate creative-
  liberty decision): width/height/thickness/finish/price are the universal,
  filterable axes of slab commerce; typed columns give CHECK constraints,
  indexed price queries and the no-drift unit guarantee. If a category ever
  needs exotic attributes, add a nullable `attributes jsonb` column
  *additively* — never rebuild as EAV.
- **Units can't drift by construction:** millimetres are canonical;
  `width_inches`/`height_inches` are PostgreSQL GENERATED columns
  (`round(mm / 25.4, 2)`), and the API derives inches in Java with identical
  rounding (`ProductVariant.toInches`, HALF_UP). Never store or accept inches.
- **Money = integer minor units (cents) + ISO-4217 code** (`base_price_cents
  bigint` + `currency varchar(3)`). Never floats, never decimals for storage.
- **Price visibility rule:** every authenticated user can browse; `price`/
  `fromPrice` are serialized ONLY when the caller's org is APPROVED — checked
  against the DB per request (not the token) so approval works without
  re-login; exporter staff always see prices. Responses carry `pricingVisible`
  and the frontend shows the "Pending approval for pricing" badge — stripping
  happens server-side, never in the client.
- `categories.coordinator_email` is internal order-routing data: exposed on
  `/admin` DTOs only, never on buyer-facing responses (test-enforced).
- Product images: `next/image` with `picsum.photos` allowed in
  `next.config.ts` as a dev-only placeholder host until the S3 bucket exists;
  products without an image render the deterministic `StonePlaceholder`
  gradient.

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

## Ordering & LC ledger (implemented — executive call)

- **Margin is persisted at order time, NOT derived on reads** (deliberate
  creative-liberty decision): the LC ledger is a financial audit trail, and an
  entry must record what was true when it happened. Every row persists the
  margin amount AND the rate in force (`margin_rate_percent`;
  `app.orders.partner-margin-rate-percent`, env `PARTNER_MARGIN_RATE`, default
  15.00) — changing the configured rate never rewrites history. Rounding:
  half-up on cents.
- **Rows are immutable:** `LcLedgerEntry` has no update methods and no
  updated_at; corrections are compensating entries, never UPDATEs/DELETEs.
- **`balance_snapshot_cents` is denormalized-but-immutable:** each row carries
  the running balance; appends are serialized per partner with a PostgreSQL
  advisory lock (`pg_advisory_xact_lock`, single-bigint key = namespace 4201
  in the high 32 bits — the two-arg form is int4-only). Ledger postings run
  with `Propagation.MANDATORY`, so order + posting commit or roll back as one.
- **Order items are historical documents:** price + full specs (mm, derived
  inches, finish, product/category names, variant public id) frozen as JSONB
  at placement. Variants with order history cannot be hard-deleted (FK 409 —
  intentional).
- **Placement rules (service-enforced, test-covered):** buyer org APPROVED and
  not the exporter; partner must be an APPROVED `DELIVERY_PARTNER` and never
  the buyer itself; one currency per order; duplicate variant lines merge.
- **Frontend cart** is client-side localStorage (`exportapp.cart.v1`) with
  indicative prices only — the backend re-snapshots authoritative prices at
  checkout. Orders go through the `placeOrder` server action.

## Fulfilment & settlements (implemented — V5 decisions)

- **Order state machine** (enforced in the `Order` entity, partner-scoped API
  `PATCH /api/v1/partner/orders/{id}/status`):
  PENDING_PARTNER_APPROVAL → IN_TRANSIT → DELIVERED, or
  PENDING_PARTNER_APPROVAL → REJECTED_BY_PARTNER. Anything else is a 409.
  Because only *pending* orders can be rejected, a margin can never be
  reversed twice through the API.
- **Ledger entry model refined in V5:** two orthogonal columns — `entry_type`
  (CREDIT/DEBIT, the direction/sign) and `entry_kind` (MARGIN_CREDIT /
  MARGIN_REVERSAL / SETTLEMENT, the semantics) — with a DB CHECK binding kind
  to direction. `margin_amount_cents` was renamed **`amount_cents`**
  (settlements aren't margins); `reference_note` (operator-supplied external
  ref) is separate from the system-generated `description`.
- **Compensating transactions:** rejecting an order posts a MARGIN_REVERSAL
  DEBIT of exactly the original margin at the original rate, linked via
  `reversal_of_id` — whose **UNIQUE constraint makes double-reversal
  impossible at the database level**, independent of application logic. Same
  advisory-lock + MANDATORY-propagation discipline as the credit.
- **Settlements** (`POST /api/v1/admin/ledgers/{partnerId}/settle`, exporter
  only): DEBIT capped at the outstanding balance (no accidental negative
  ledgers; overpayment support would be a deliberate product decision).
  Currency guard: a partner's ledger is single-currency until per-currency
  accounts exist — posting a mismatched currency is a 409.
- Read APIs: `GET /api/v1/partner/ledger` (own statement + balance, partner
  only), `GET /api/v1/admin/ledgers` (all partner balances, exporter only),
  `GET /api/v1/partner/orders` (assigned orders with buyer names).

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

- Feature code in `src/features/<domain>/` (components/hooks/api per feature —
  `features/auth` is the reference implementation); shared primitives in
  `src/components/`; shadcn components in `src/components/ui` are owned code —
  edit deliberately, keep tokens intact. Base UI primitives compose via the
  `render` prop (`<Button render={<Link …/>}>`), not Radix's `asChild`.
- Forms: react-hook-form + `zodResolver`, schemas in `features/<domain>/schemas.ts`
  shared by the client form and the server action (server always re-validates).
  The `react-hooks/incompatible-library` lint warning on RHF components is
  expected: the React Compiler skips them, nothing to fix.
- `frontend/AGENTS.md` warns: Next 16 differs from training data — check
  `node_modules/next/dist/docs/` before using unfamiliar APIs.
- Never hand-write API response types; regenerate with `npm run gen:api`.

## Definition of done

Frontend: `npm run lint && npm run typecheck && npm run build`.
Backend: `mvnw.cmd test` (Docker running).
Both must pass before any task is called complete; keep `docs/architecture.md`
current when domain rules change.
