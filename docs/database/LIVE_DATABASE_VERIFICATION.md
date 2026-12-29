# Live PostgreSQL 18 Verification Report

**Date:** 2026-12-26  
**Engine:** PostgreSQL 18 (`127.0.0.1:5433/awe_dev` — isolated cluster, existing data untouched)  
**Scripts Applied (in exact order, `ON_ERROR_STOP=1`):**
1. `database/schema/AWE-V3.1.sql` — **PASSED** (0 errors)
2. `database/schema/AWE-RLS.sql` — **PASSED** (0 errors)
3. `database/seeds/AWE-Dev-Seed.sql` — **PASSED** (fixed end-to-start step insert order to satisfy `chk_awe_workflow_steps_end_next`)

## Catalog Verification Metrics

| Metric | Expected | Verified Live Value | Status |
|---|---|---|---|
| Business Tables (`awe_%`) | 23 | **23** | VERIFIED |
| Columns (`awe_%`) | 242 | **242** | VERIFIED |
| Primary Keys | 23 | **23** | VERIFIED |
| Foreign Keys (incl. composite FKs) | — | **70** | VERIFIED |
| Unique Constraints | — | **52** | VERIFIED |
| Check Constraints | — | **59** | VERIFIED |
| Exclusion Constraints (`btree_gist`) | 1 (`awe_timer_sessions`) | **1** | VERIFIED |
| Indexes | — | **92** | VERIFIED |
| `FORCE ROW LEVEL SECURITY` Tables | 23 | **23** | VERIFIED |
| RLS Policies | 23 | **23** | VERIFIED |
| `JSONB` Columns (`old_data`, `new_data`) | 2 | **2** | VERIFIED |
| `BIGINT[]` Columns (`old_order`, `new_order`) | 2 | **2** | VERIFIED |

## Non-Superuser RLS Isolation (`awe_app` — `NOSUPERUSER`, `NOBYPASSRLS`)

| Test | Expected | Actual | Status |
|---|---|---|---|
| Query `awe_tenants` with no tenant context | `0` rows | **`0`** | VERIFIED |
| Query `awe_users` with `app.current_tenant_id = 1` | `5` rows | **`5`** | VERIFIED |
| Query `awe_users` with `app.current_tenant_id = 999` | `0` rows | **`0`** | VERIFIED |
| Cross-tenant `INSERT` (`tenant_id = 999` while tenant `1` active) | RLS Error | **`ERROR: new row violates row-level security policy for table "awe_roles"`** | VERIFIED |

## Real Bugs Caught & Fixed via Live PostgreSQL 18

1. **`AWE-Dev-Seed.sql`:** `chk_awe_workflow_steps_end_next` rejected inserting `A1` with `next_step_id = NULL`. Fixed to insert steps end-to-start (`A3` → `A2` → `A1`).
2. **`IdentityConfigurations.cs`:** EF Core inferred `Tenant.Id` as non-generated because it also participated in composite FK `(id, updated_by)`, causing PostgreSQL error `428C9`. Fixed by explicitly configuring `.ValueGeneratedOnAdd().UseIdentityAlwaysColumn()`.
3. **`WorkflowDesignService.ConfigureStepsAsync`:** Inserted all linear steps with `next_step_id = NULL` before updating links, violating `chk_awe_workflow_steps_end_next` (`23514`) on PostgreSQL. Fixed to insert linear steps end-to-start.
