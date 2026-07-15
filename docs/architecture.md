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

## 2. Actors & access

| Role                 | Who                                      | Can                                                                               |
| -------------------- | ---------------------------------------- | --------------------------------------------------------------------------------- |
| `ADMIN`              | Exporter staff                           | Manage catalog & pricing, designate serving fabricators, approve LC fulfilment orders, oversee shipments & ledger |
| `FABRICATOR`         | Buyer                                    | Browse catalog, see their price list, place orders, pick a delivery partner, track deliveries |
| `SERVING_FABRICATOR` | Delivery partner (superset of fabricator)| Everything a fabricator can, plus: manage hub inventory, place LC fulfilment orders, fulfil assigned orders, view LC balance & statements |

A serving fabricator is a *designation on top of* a fabricator account, not a
separate account type — model it as an additional role/capability, never a
parallel user record.

## 3. Core flows

1. **Catalog browse** — fabricator sees products with variant matrix (thickness
   × finish × size) and *their* prices (price-list resolution, §6).
2. **Order placement** — fabricator builds a cart, chooses a nearby serving
   fabricator as delivery partner (filtered by service area), submits.
3. **Fulfilment** — the serving fabricator serves the order from hub stock; when
   replenishing, they place an LC fulfilment order with the admin.
4. **Import & billing** — goods are exported to the local corporate entity,
   which handles domestic invoicing; the delivery partner executes the final
   mile at their ~15% margin.
5. **Settlement** — LC utilisation and repayments post to the partner's ledger;
   balances are always derived from postings.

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

- **Dimensions:** canonical storage is **millimetres (integer)**. Inches are
  *derived at presentation time* (1 in = 25.4 mm) — never stored, so the two
  units can never disagree. Thickness is a variant attribute (e.g. 20, 30 mm);
  finishes are an enumerated attribute (e.g. `POLISHED`, `MATT`).
- **Money:** `numeric(14,2)` + ISO-4217 currency code column; never floats.
  Percentages (partner margin) as `numeric(5,2)`.
- **Pricing:** prices resolve through **price lists** (base list + per-partner /
  per-customer overrides), enabling the "custom pricing" requirement without
  per-row special cases.
- **LC ledger:** immutable double-entry postings; a balance is `SUM(postings)`,
  never a mutable column. Corrections are reversing entries.
- **Schema:** owned by Flyway (`V<N>__description.sql`), snake_case names,
  `timestamptz` in UTC, `citext` for natural keys like e-mail.
- **IDs:** `bigint identity` primary keys internally; UUIDv7 public identifiers
  on API-exposed aggregates (orders, users) so URLs never leak row counts.

## 7. Security model (next phase)

Stateless JWT: short-lived access token + rotating refresh token. Authorities
from roles in §2; method-level checks (`@PreAuthorize`) at module service
boundaries. Current state: everything except `/api/v1/ping`, health and API
docs already answers 401 — endpoints are born secure. Swagger UI and
`/v3/api-docs` must be disabled in production profiles
(`springdoc.api-docs.enabled=false`, `springdoc.swagger-ui.enabled=false`).

## 8. Performance & scaling roadmap

| Concern            | Now                                     | When metrics demand                        |
| ------------------ | --------------------------------------- | ------------------------------------------ |
| Catalog search     | `pg_trgm` + proper composite indexes    | OpenSearch/Meilisearch read model          |
| Caching            | HTTP caching + RSC/Query caches         | Redis for hot price-list resolution        |
| Concurrency        | Virtual threads, pooled JDBC (Hikari)   | Read replicas; module extraction           |
| Delivery geography | Service-area table per partner          | PostGIS radius/geo queries                 |

API latency budget: p95 < 150 ms for catalog reads, < 400 ms for order writes
(excluding network), measured at the actuator metrics endpoint.
