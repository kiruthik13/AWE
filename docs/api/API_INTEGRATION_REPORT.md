# API & External Integration Verification Report

**Date:** 2026-12-26  
**Live Host:** `http://127.0.0.1:5099` (connected to live PostgreSQL 18 `127.0.0.1:5433/awe_dev`)

## Live Runtime Endpoint Checks

| Endpoint | Result | Verification Status |
|---|---|---|
| `GET /health` | `{"status":"Healthy","database":"Connected"}` | **Runtime verified** |
| `POST /api/v1/auth/dev-token` | Issued signed JWT for `Priya Nair (ACME, ADMIN)` | **Runtime verified** |
| `GET /api/v1/dashboards/admin` | Returned live PostgreSQL metrics (zero hardcoded values) | **Runtime verified** |
| `GET /api/v1/integration/workflows` | Discovered `[2] INVOICE_APPROVAL v1` | **Runtime verified** |
| `POST /api/v1/integration/workflows/start` | Created Workflow Instance `ID=2`, `RUNNING` (`INV-2026-102259`) | **Runtime verified** |
| `POST /api/v1/integration/workflows/start` (duplicate `request_key`) | Idempotent retry returned same `ID=2` | **Runtime verified** |
| `GET /api/v1/integration/workflow-instances/2/current-activity` | Returned `A1 - Verify Invoice Details (READY)` | **Runtime verified** |
| `GET /api/v1/integration/workflow-instances/2/history` | Returned `0%`, `3` activities | **Runtime verified** |

## External Client (`integrations/dotnet-client` — `AWE.InvoiceClient`)

Executed directly against the live API + PostgreSQL 18 with exit code **`0`** — completed full discovery, idempotent start, retry deduplication, current activity, and history retrieval.

## Pending / External Prerequisites

- **SMTP Delivery:** No Mailpit/MailHog SMTP server is installed locally, so live SMTP transport delivery was **not** run in this environment (code compiles and retry/logging logic is implemented in `NotificationDispatcherWorker`).
- **External OIDC Authority:** Development JWT issuer (`/api/v1/auth/dev-token`) is runtime verified; external Keycloak/Azure AD OIDC Authority integration requires supplying `Authentication:Authority`.
