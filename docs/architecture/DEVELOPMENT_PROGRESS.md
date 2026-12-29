# AWE (Activity Workflow Engine) — Development Progress

**Last Updated:** 2026-12-26  
**Target Schema:** V3.1 (23 tables, 242 columns, PostgreSQL)  
**Architecture:** Modular Monolith + Clean Architecture (.NET 10, EF Core, Npgsql)

---

## Schema Inspection Findings & Conflicts Reported

1. **Missing `AWE-V3.1.sql` file:** No `.sql` file was present in the workspace, Downloads, Desktop, or Documents. The full V3.1 specification PDF (`AWE___Database_Design_and_Table_Structure .pdf`, 17 pages, 23 tables, 242 columns) was found in `C:\Users\Kathik\Downloads` and used as the authoritative source of truth. Generated [`database/AWE-V3.1.sql`](../database/AWE-V3.1.sql) and [`database/AWE-RLS.sql`](../database/AWE-RLS.sql) directly from it.
2. **Documentation summary table typo (Page 17):** The V3.1 PDF summary table lists Activity Module as **63** columns, whereas the actual column definitions across the 5 Activity tables total **66** columns (`14 + 18 + 12 + 12 + 10 = 66`). The grand total of **242** columns matches the actual column sum (`38 + 66 + 43 + 7 + 39 + 38 + 11 = 242`).
3. **Environment note:** PostgreSQL 18 directory exists (`C:\Program Files\PostgreSQL\18`), though no running Windows PostgreSQL service or `psql.exe` in `PATH` / `bin` was detected. Docker CLI is not installed on this machine. Integration tests use EF Core InMemory for schema/filter checks until a live PostgreSQL instance is started.

---

## Module Progress

| Phase | Module | Status | Notes |
|---|---|---|---|
| **Phase 1** | Solution Init, Clean Architecture, V3.1 SQL/RLS, Domain (23 entities), EF Core Configs (23 tables / 242 cols), Tenant Filters, API & Worker Composition Roots, Architecture & Schema Tests | **Completed & Verified** | 0 build errors; all unit, architecture, and schema/tenant tests passing |
| **Phase 2** | Identity, OIDC/JWT Auth, Tenant Middleware, Dynamic Roles, User-Role Mapping, Company Modules, Audit Service | Pending | |
| **Phase 3** | Activity Definitions, Workflow Definitions, Steps, Validation & Publishing | Pending | |
| **Phase 4** | Workflow Execution, External REST API (`request_key`), Activity Execution, Progress/Blockers, Reviews, Attachments, Sequence Reordering | Pending | |
| **Phase 5** | Timer Session Management (Start/Pause/Resume/Stop, overlap protection) | Pending | |
| **Phase 6** | Dynamic Escalation Engine, Notification Queue, Background Workers (SLA, Timer, Escalation, Retry), SignalR Bridge, MailKit | Pending | |
| **Phase 7** | React + TypeScript Frontend (Vite, Tailwind, React Query, SignalR, RHF+Zod) | Pending | |
| **Phase 8** | Sample .NET Integration Client, Postman Collection, Docker Compose, Dev Seed Data, README | Pending | |

---

## Known Issues / Open Items

- Live PostgreSQL connection string credentials must be supplied via environment variables / User Secrets before running `AWE-V3.1.sql` and `AWE-RLS.sql`.
- `AWE.ArchitectureTests` references `FluentAssertions` transitively; if needed we will keep standard xUnit assertions.
