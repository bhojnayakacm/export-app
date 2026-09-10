# ExportApp — Architecture & Domain Reference

Living reference for the business model and system design. Update it whenever a
domain rule or architectural decision changes; `CLAUDE.md` stays operational and
points here for depth.

## 1. Business model

The company exports quartz, tiles and natural stone directly from manufacturing
to fabricators, bypassing wholesalers — fabricators pay less, the exporter keeps
the wholesale margin. Materials are exported to the company's own local
corporate entity in the destination market, which issues localized domestic
invoices.

**Delivery-partner network.** Roughly 5 in every 100 registered fabricators are
designated *serving fabricators* (delivery partners). They act as localized hub
distributors handling final-mile delivery from the import location to nearby
fabricators, earning ~15% margin on those transactions. They replenish inventory
by placing fulfilment orders with the admin on a **Letter of Credit (LC)**
basis. Standard fabricators choose their preferred local delivery partner
in-app when ordering.

## 2. Actors & access (implemented in Step 2)

The platform is B2B multi-tenant: **companies (organizations) are the tenant
unit**, users always belong to exactly one organization, and authority is the
combination of two dimensions:

**Organization type** (`organizations.type`):

| Type                  | Who                            | Capability scope                                                       |
| --------------------- | ------------------------------ | ---------------------------------------------------------------------- |
| `EXPORTER`            | The platform owner (us)        | Catalog & pricing, approving companies, LC approvals, shipments, ledger |
| `STANDARD_FABRICATOR` | Buyer                          | Browse catalog at their price list, order, choose a delivery partner    |
| `DELIVERY_PARTNER`    | Serving fabricator             | Everything a fabricator can, plus hub inventory, LC fulfilment orders, assigned deliveries |

**User role within the organization** (`users.role`): `ORG_ADMIN` (manages the
company account, full commercial authority) and `PURCHASING_AGENT` (places
orders). An ORG_ADMIN of the EXPORTER organization is platform staff.

`EXPORTER` cannot be self-registered (not representable in the registration
DTO). A fabricator becomes a delivery partner by an admin changing the
organization's type — never by a parallel account. New organizations start
`PENDING`; ordering unlocks at `APPROVED`.

## 3. Core flows

1. **Catalog browse** — fabricator sees products with variant matrix (thickness
   × finish × size) and *their* prices (price-list resolution, §6).
2. **Order placement** — fabricator builds a cart, chooses a nearby serving
   fabricator as delivery partner (filtered by service area), submits.
3. **Fulfilment (implemented)** — the serving fabricator accepts the order
   (IN_TRANSIT) and completes it (DELIVERED), or rejects it — which posts an
   exact compensating MARGIN_REVERSAL to their LC ledger. Hub replenishment
   via LC fulfilment orders with the admin is a later phase.
4. **Import & billing** — goods are exported to the local corporate entity,
   which handles domestic invoicing; the delivery partner executes the final
   mile at their ~15% margin.
5. **Settlement (implemented)** — offline LC payments are recorded by exporter
   staff as SETTLEMENT debits (with an external payment reference), capped at
   the outstanding balance; balances always derive from the posting history.

## 4. System architecture

```
Next.js 16 (RSC-first UI)  ──HTTP/JSON──▶  Spring Boot 4 modular monolith  ──JDBC──▶  PostgreSQL 17
        ▲                                        │
        └── typed client (openapi-typescript) ◀── springdoc OpenAPI (/v3/api-docs)
```

- **One backend, modular inside** (§5) — microservices are a scaling step, not a
  starting point. Java 21 virtual threads give blocking-JDBC code massive
  concurrency without reactive complexity.
- **The OpenAPI document is the API contract of record.** The frontend never
  hand-writes response types: `npm run gen:api` regenerates
  `src/lib/api-types.gen.ts` from the running backend.
- **PostgreSQL is the single source of truth.** Search uses `pg_trgm` trigram
  indexes until metrics justify OpenSearch; caching is introduced only when
  measured (Redis is a later, deliberate addition).

## 5. Backend modules (`com.exportapp.api.*`)

| Module      | Owns                                                                    |
| ----------- | ----------------------------------------------------------------------- |
| `catalog`   | Products, variants (thickness/finish/size), price lists, availability   |
| `identity`  | Users, roles, JWT authentication                                        |
| `orders`    | Fabricator orders, LC fulfilment orders, order lifecycle                 |
| `partners`  | Serving-fabricator designation, service areas, margin configuration     |
| `ledger`    | LC credit lines, double-entry postings, settlements                     |
| `logistics` | Import shipments, local-entity billing handoff, final-mile deliveries   |
| `common`    | Shared kernel: web plumbing, error contracts, money/dimension values    |

**Dependency rule:** modules may depend on `common`; they must not reach into
each other's internals. Cross-module interaction goes through public services
(or domain events, once introduced). This keeps later extraction of any module
into a service cheap.

## 6. Data conventions

- **Dimensions:** canonical storage is **millimetres (integer)**. The variant
  table also exposes `width_inches`/`height_inches` as PostgreSQL **GENERATED
  columns** (`round(mm / 25.4, 2)`) for SQL consumers, and the API derives
  inches in Java with identical rounding — derived in both layers, stored as
  input nowhere, so the two units can never disagree (test-enforced).
  Thickness is a variant attribute (e.g. 20, 30 mm); finishes are an
  enumerated attribute (`POLISHED`, `MATT`, `HONED`, `LEATHERED`, `FLAMED`,
  `BRUSHED`).
- **Money:** integer **minor units** (`*_cents bigint`) + ISO-4217 currency
  code column; never floats, never fractional storage. Percentages (partner
  margin) as `numeric(5,2)`.
- **Pricing:** prices resolve through **price lists** (base list + per-partner /
  per-customer overrides), enabling the "custom pricing" requirement without
  per-row special cases.
- **LC ledger (implemented):** immutable, append-only postings — no updates,
  no deletes, corrections are reversing entries. Each row persists the margin
  amount, the rate in force at write time, and a running
  `balance_snapshot_cents` (denormalized but immutable; appends are serialized
  per partner via a transaction-scoped advisory lock). Ledger postings commit
  atomically with the order that caused them.
- **Order snapshots (implemented):** order items freeze price and full specs
  (mm + derived inches + finish + names) as JSONB at placement; the partner's
  name is snapshotted onto the order row.
- **Schema:** owned by Flyway (`V<N>__description.sql`), snake_case names,
  `timestamptz` in UTC. Natural keys (e-mail, tax number) are normalized at
  write time in the service layer (lower/trim) rather than using `citext`, to
  keep Hibernate schema validation exact; the extension stays available.
- **Enums:** `varchar(32)` + CHECK constraint (cheap to evolve), mirrored by
  Java enums with `@Enumerated(STRING)`.
- **IDs:** `bigint identity` primary keys internally; UUIDv7 public identifiers
  on API-exposed aggregates (orders, users) so URLs never leak row counts.

## 7. Security model (implemented in Step 2)

Stateless HS256 JWT via Spring Security 7's OAuth2 resource-server support —
no custom filters, no sessions, no per-request DB lookup:

- **Claims are the tenant identity:** `uid` (user id), `org` (organization id),
  `role`, `org_type`, `sub` = user public UUID, `iss=exportapp-api`, 8h TTL
  (`app.security.jwt.*`, env `JWT_SECRET` ≥ 32 bytes base64, `JWT_TTL`).
  Business modules read them via `AuthenticatedPrincipal.from(jwt)` and must
  scope every query by `organizationId` — never trust a client-sent org id.
- **Authorities:** `ROLE_<role>` + `ORG_TYPE_<type>` for `@PreAuthorize` checks
  along both dimensions (method security is enabled).
- **Passwords:** delegating encoder (`{bcrypt}` prefix, algorithm-migratable),
  72-byte password cap, timing-uniform login (dummy hash for unknown e-mails),
  one generic 401 message — no account enumeration.
- **Frontend session (BFF pattern):** Next.js server actions call the API and
  keep the JWT in an HTTP-only, SameSite=Lax first-party cookie
  (`exportapp_session`); browser JS never sees the token. Server Components
  forward it as a Bearer header. The Next side only decodes the payload for UX;
  the Spring API re-validates the signature on every call.
- Public surface: `POST /api/v1/auth/register-company`, `POST /api/v1/auth/login`,
  ping/health/docs. Everything else answers 401. Swagger UI and `/v3/api-docs`
  must be disabled in production profiles (`springdoc.api-docs.enabled=false`,
  `springdoc.swagger-ui.enabled=false`).

**Planned hardening (next):** refresh-token rotation (shorter access TTL),
e-mail verification on registration, login rate limiting, and admin endpoints
for the approval queue.

## 8. Performance & scaling roadmap

| Concern            | Now                                     | When metrics demand                        |
| ------------------ | --------------------------------------- | ------------------------------------------ |
| Catalog search     | `pg_trgm` + proper composite indexes    | OpenSearch/Meilisearch read model          |
| Caching            | HTTP caching + RSC/Query caches         | Redis for hot price-list resolution        |
| Concurrency        | Virtual threads, pooled JDBC (Hikari)   | Read replicas; module extraction           |
| Delivery geography | Service-area table per partner          | PostGIS radius/geo queries                 |

API latency budget: p95 < 150 ms for catalog reads, < 400 ms for order writes
(excluding network), measured at the actuator metrics endpoint.
