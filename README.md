# AWE — Activity Workflow Engine

Multi-tenant, configurable **Activity Workflow Engine** built with **Clean Architecture Modular Monolith**, **Java 21**, **Spring Boot 3.4**, **Hibernate ORM + PostgreSQL 18 (RLS)**, **Spring Security (JWT)**, and **React + TypeScript + Vite + Tailwind CSS**.

---

## Current Project Status

**Last Updated:** 2026-12-29  
**Schema Version:** V3.1 (23 tables, 242 columns, PostgreSQL + FORCE RLS)  
**Overall Build Status:** Java Backend (9/9 Maven modules) & Frontend compile with **0 errors** | **All automated & live DB tests passing**

| Area | Status | Details |
|---|---|---|
| **Database Schema & RLS** | Live PostgreSQL Verified | `database/schema/AWE-V3.1.sql` (23 tables, 242 cols), `AWE-RLS.sql` (`FORCE ROW LEVEL SECURITY`), `AWE-Dev-Seed.sql`, `AWE-Demo-Data.sql` |
| **Java Spring Boot Backend** | Completed & Verified | Maven Multi-Module Clean Architecture: `awe-domain`, `awe-application`, `awe-infrastructure`, `awe-worker`, `awe-api` + 3 test modules |
| **Hibernate ORM Validation** | Live PostgreSQL Verified | `ddl-auto: ${AWE_HIBERNATE_DDL:validate}` — validates all 23 entities & 242 columns against `awe_dev` |
| **Identity, Auth & RBAC** | Live Verified | JWT bearer + dev token endpoint, PostgreSQL RLS `DataSource` wrapper, `ADMIN` / `EMPLOYEE` backend & frontend route guards (`HTTP 403` enforced) |
| **Activity & Workflow Designer** | Live Verified | `STANDARD` (`From–To` time window + duration) & `TIMER` (live stopwatch, pause/resume/stop, duplicate guard), linear step validation, publish & retire |
| **Execution, Reviews & Timers** | Live Verified | Idempotent start (`request_key`), assign/reassign, progress & blockers, review reject/resubmit/approve, employee confirmation, auto-next activation |
| **Frontend (`frontend/`)** | Completed & Verified | React + TypeScript + Vite (warm editorial theme, centered `AlertModal`, live ticking timers & SLA windows) |
| **SMTP / Mailpit** | Pending | Local machine has no Mailpit/MailHog SMTP server |

---

## Automated Verification Summary

- **`backend/` (9/9 Maven modules):** `mvn clean package` → **`BUILD SUCCESS`**
- **`awe-unit-tests`:** **2/2 passed** (10-state transition rules)
- **`awe-integration-tests`:** **1/1 passed** (Live PostgreSQL 18 `awe_dev` + Hibernate ORM `validate`)
- **`awe-architecture-tests`:** **2/2 passed** (ArchUnit Clean Architecture dependency rules)
- **`frontend/`:** `tsc -b && vite build` → **0 errors**

---

## Repository Layout

```text
AWE/
├── backend/                    (Java 21 + Spring Boot 3.4 + Hibernate ORM + Maven Multi-Module)
│   ├── pom.xml
│   ├── run-java.ps1
│   ├── src/
│   │   ├── awe-domain/         (23 pure JPA entities & constants — zero Spring deps)
│   │   ├── awe-application/    (DTOs, repositories, services, exceptions, TenantContext)
│   │   ├── awe-infrastructure/ (Hibernate RLS DataSource, JWT, SecurityConfig)
│   │   ├── awe-worker/         (@Scheduled SLA, escalation, notification jobs)
│   │   └── awe-api/            (Spring Boot composition root, controllers, application.yml)
│   └── tests/
│       ├── awe-unit-tests/
│       ├── awe-integration-tests/
│       └── awe-architecture-tests/
├── frontend/                   (React + TypeScript + Vite + Tailwind CSS)
├── database/
│   ├── schema/                 (AWE-V3.1.sql, AWE-RLS.sql)
│   ├── migrations/
│   └── seeds/                  (AWE-Dev-Seed.sql, AWE-Demo-Data.sql)
├── tools/
│   └── apache-maven-3.9.9/     (Portable Maven runtime)
├── integrations/
│   ├── sample-app/
│   └── postman/                (AWE.postman_collection.json)
├── docs/
│   ├── architecture/
│   ├── database/
│   ├── api/
│   └── workflows/
├── deployment/
│   ├── docker/
│   └── nginx/
├── start-awe.ps1
├── stop-awe.ps1
│   └── nginx/                  (default.conf)
├── docker-compose.yml
├── .env.example
├── .gitignore
└── README.md
```

---

## Pending / Next Steps

1. Start a live PostgreSQL instance (or run `docker compose up --build`) and apply:
   - `database/schema/AWE-V3.1.sql`
   - `database/schema/AWE-RLS.sql`
   - `database/seeds/AWE-Dev-Seed.sql` (dev only)
2. Configure production OIDC `Authority` / `Audience` and SMTP credentials via environment variables or User Secrets.
3. Run `integrations/dotnet-client` against the live API to verify external Invoice Management integration end-to-end.

## Quick Start (Local Windows — No Docker Required)

See [`LOCAL_SETUP_GUIDE.md`](LOCAL_SETUP_GUIDE.md) for pgAdmin 4 registration and `.NET User Secrets` setup.

```powershell
# Start API + Worker + Frontend (uses local PostgreSQL 18 on 127.0.0.1:5432)
.\start-awe.ps1

# Stop only AWE processes (leaves PostgreSQL running)
.\stop-awe.ps1
```

- **Frontend:** `http://localhost:5173`
- **API / Swagger:** `http://localhost:5000/swagger`
- **Health Check:** `http://localhost:5000/health`
- **SignalR Hub:** `http://localhost:5000/hubs/notifications`

*(Optional Docker Compose files remain in `docker-compose.yml` and `deployment/docker/` for containerized deployment only.)*

## Documentation

- [`docs/database/SCHEMA_COMPARISON_REPORT.md`](docs/database/SCHEMA_COMPARISON_REPORT.md) — V3.1 SQL vs EF Core mapping report (23 tables, 242 columns).
- [`docs/architecture/DEVELOPMENT_PROGRESS.md`](docs/architecture/DEVELOPMENT_PROGRESS.md) — Phase-by-phase notes and schema findings.
- [`integrations/postman/AWE.postman_collection.json`](integrations/postman/AWE.postman_collection.json) — Postman API collection.
