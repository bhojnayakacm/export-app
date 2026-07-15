# ExportApp

Direct-from-manufacturer B2B platform for quartz, tiles and natural stone.
Fabricators buy at source prices; a network of serving fabricators (delivery
partners) handles final-mile distribution on a Letter-of-Credit basis.
*(“ExportApp” is a working title.)*

| Directory   | Contents                                                        |
| ----------- | --------------------------------------------------------------- |
| `frontend/` | Next.js 16 storefront & dashboards (TypeScript, Tailwind 4)     |
| `backend/`  | Spring Boot 4 platform API (Java 21, modular monolith)          |
| `infra/`    | Local infrastructure (PostgreSQL 17 via Docker Compose)         |
| `docs/`     | Architecture & domain reference                                 |

## Quickstart

```bash
# 1. Database
docker compose -f infra/docker-compose.yml up -d

# 2. API — http://localhost:8080 (Swagger at /swagger-ui.html)
cd backend && ./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run

# 3. Storefront — http://localhost:3000
cd frontend && npm install && npm run dev
```

Read [`CLAUDE.md`](CLAUDE.md) for working conventions and the strict UI/UX
performance boundaries, and [`docs/architecture.md`](docs/architecture.md) for
the business model and domain design.
