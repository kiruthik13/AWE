# End-to-End Test Report

**Date:** 2026-12-26

## Test Suite Results

| Test Project | Passed | Failed | Scope |
|---|---|---|---|
| `AWE.UnitTests` | **17** | 0 | Activity status transition state machine |
| `AWE.ArchitectureTests` | **5** | 0 | Clean Architecture layer dependency rules (Domain independence) |
| `AWE.IntegrationTests` (InMemory) | **6** | 0 | 23 tables / 242 columns, tenant query filter, cross-tenant write guard, cycle validation, full Invoice lifecycle |
| `AWE.IntegrationTests` (`LivePostgresTests`) | **1** | 0 | **LIVE PostgreSQL 18** ABC Technologies 4-step Invoice workflow (Priya, Karthik, Arun, Meena, Kumar, Divya; A1→A2[TIMER]→A3→A4; blocker report+resolve; reject/resubmit/approve/confirm; auto-next activation; non-superuser RLS; `btree_gist` overlapping timer rejection; `COMPLETED` at 100%) |

## Live API & Client E2E

- `AWE.API` started against `127.0.0.1:5433/awe_dev`.
- `/health` returned `Healthy / Connected`.
- `AWE.InvoiceClient` ran end-to-end against live API with exit code `0`.

## Not Verified in This Environment

- Live SMTP delivery via Mailpit/MailHog (no local SMTP catcher installed).
- Live browser UI click-through.
- Docker Compose startup (`docker` CLI is not installed on this machine).
