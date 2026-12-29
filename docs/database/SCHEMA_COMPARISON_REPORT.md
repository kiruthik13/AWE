# AWE V3.1 Schema vs EF Core Entity Mapping Comparison Report

**Generated:** 2026-12-26  
**Authoritative Spec:** `AWE___Database_Design_and_Table_Structure .pdf` (17 pages, V3.1)  
**SQL Script:** [`database/AWE-V3.1.sql`](../database/AWE-V3.1.sql)  
**RLS Policies:** [`database/AWE-RLS.sql`](../database/AWE-RLS.sql)  
**Automated Check:** `AWE.IntegrationTests.SchemaMappingTests.DbContext_Maps_Exactly_23_Tables_And_242_Columns` (**PASSED**)

| # | Module | Table Name | SQL Columns | EF Core Mapped Columns | Composite FK / Key Notes | Status |
|---|---|---|---|---|---|---|
| 1 | Shared | `awe_tenants` | 8 | 8 | `uq_awe_tenants_code`; deferred composite FK `updated_by` | MATCH |
| 2 | Shared | `awe_users` | 8 | 8 | `uq_awe_users_tenant_id`, `subject_ref`, `email`; no password column | MATCH |
| 3 | Shared | `awe_roles` | 7 | 7 | `uq_awe_roles_tenant_id`, `(tenant_id, role_code)` | MATCH |
| 4 | Shared | `awe_user_roles` | 5 | 5 | `uq_awe_user_roles_grant (tenant_id, user_id, role_id)` | MATCH |
| 5 | Shared | `awe_company_modules` | 10 | 10 | `uq_awe_company_modules_tenant_code` | MATCH |
| 6 | Activity | `awe_activity_defs` | 14 | 14 | `uq_awe_activity_defs_tenant_id_module`, type check constraint | MATCH |
| 7 | Activity | `awe_activity_instances` | 18 | 18 | `one_current` partial unique index, `run_position` unique deferrable | MATCH |
| 8 | Activity | `awe_activity_updates` | 12 | 12 | `PROGRESS` / `BLOCKER` check constraints, timeline & open blocker indexes | MATCH |
| 9 | Activity | `awe_activity_reviews` | 12 | 12 | `one_pending_or_approved` partial unique index, attempt uniqueness | MATCH |
| 10 | Activity | `awe_activity_attachments` | 10 | 10 | Composite FK `(tenant_id, review_id, activity_instance_id)` | MATCH |
| 11 | Workflow | `awe_workflow_defs` | 12 | 12 | `uq_awe_workflow_defs_tenant_id_module`, publish check constraint | MATCH |
| 12 | Workflow | `awe_workflow_steps` | 10 | 10 | `one_start`/`one_end` partial unique indexes, deferrable `next_step_id` | MATCH |
| 13 | Workflow | `awe_workflow_instances` | 12 | 12 | `uq_awe_workflow_instances_req_key`, cancel reason check | MATCH |
| 14 | Workflow | `awe_sequence_changes` | 9 | 9 | PostgreSQL `bigint[]` for `old_order`, `new_order` | MATCH |
| 15 | Timer | `awe_timer_sessions` | 7 | 7 | `btree_gist` exclusion constraint + `one_open` partial unique index | MATCH |
| 16 | Escalation | `awe_escalation_rules` | 12 | 12 | Positive integer level (no 3-level cap), channel check | MATCH |
| 17 | Escalation | `awe_escalation_role_mapping` | 7 | 7 | `uq_awe_esc_role_map_rule_role`, `PRIMARY`/`SECONDARY` | MATCH |
| 18 | Escalation | `awe_escalation_logs` | 12 | 12 | `uq_awe_escalation_logs_act_lvl`, response/final due indexes | MATCH |
| 19 | Escalation | `awe_escalation_responses` | 8 | 8 | `uq_awe_escalation_responses_dedup`, `ACKNOWLEDGED`/`RESOLVED` | MATCH |
| 20 | Notification | `awe_notification_templates` | 9 | 9 | `uq_awe_notif_templates_code_ch`, `(tenant_id, id, channel)` | MATCH |
| 21 | Notification | `awe_notifications` | 20 | 20 | `uq_awe_notifications_event_dedup`, `ESCALATION`/`FINAL_ADMIN` link check | MATCH |
| 22 | Notification | `awe_notification_logs` | 9 | 9 | `uq_awe_notification_logs_attempt` | MATCH |
| 23 | Audit | `awe_audit_logs` | 11 | 11 | PostgreSQL `jsonb` for `old_data`/`new_data`, reassignment reason check | MATCH |

**Total:** **23 Tables** / **242 Columns** — **100% Match**  

> **Discrepancy Note:** PDF Page 17 summary table prints "63" for Activity Module, while the actual 5 Activity table definitions total `14 + 18 + 12 + 12 + 10 = 66`. The grand total of **242** matches the actual sum (`38 + 66 + 43 + 7 + 39 + 38 + 11 = 242`).
