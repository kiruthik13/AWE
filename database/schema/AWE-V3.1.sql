-- =============================================================================
-- AWE (Activity Workflow Engine) — Database Schema V3.1 (PostgreSQL)
-- Generated directly from: AWE – Database Design and Table Structure (V3.1)
-- Exactly 23 business tables, 242 columns.
-- Note: Original AWE-V3.1.sql file was not present in the workspace/downloads;
--       this script faithfully implements the complete V3.1 PDF specification.
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS btree_gist;

-- =============================================================================
-- 1. Shared – Tenant and User Management (5 tables, 38 columns)
-- =============================================================================

-- 1.1 tenants (8 columns)
CREATE TABLE tenants (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_code TEXT        NOT NULL,
    name        TEXT        NOT NULL,
    time_zone   TEXT        NOT NULL DEFAULT 'UTC',
    is_active   BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by  BIGINT,
    CONSTRAINT uq_awe_tenants_code UNIQUE (tenant_code)
);

-- 1.2 users (8 columns)
CREATE TABLE users (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id    BIGINT      NOT NULL REFERENCES tenants(id),
    subject_ref  TEXT        NOT NULL,
    display_name TEXT        NOT NULL,
    email        TEXT        NOT NULL,
    is_active    BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_awe_users_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_users_tenant_subject UNIQUE (tenant_id, subject_ref),
    CONSTRAINT uq_awe_users_tenant_email UNIQUE (tenant_id, email)
);

-- Deferred composite FK for tenants.updated_by -> users(tenant_id, id)
ALTER TABLE tenants
    ADD CONSTRAINT fk_awe_tenants_updated_by
    FOREIGN KEY (id, updated_by)
    REFERENCES users (tenant_id, id)
    DEFERRABLE INITIALLY DEFERRED;

-- 1.3 roles (7 columns)
CREATE TABLE roles (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id   BIGINT      NOT NULL REFERENCES tenants(id),
    role_code   TEXT        NOT NULL,
    role_name   TEXT        NOT NULL,
    description TEXT,
    is_active   BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_awe_roles_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_roles_tenant_code UNIQUE (tenant_id, role_code)
);

-- 1.4 user_roles (5 columns)
CREATE TABLE user_roles (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id  BIGINT      NOT NULL REFERENCES tenants(id),
    user_id    BIGINT      NOT NULL,
    role_id    BIGINT      NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_awe_user_roles_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_user_roles_grant UNIQUE (tenant_id, user_id, role_id),
    CONSTRAINT fk_awe_user_roles_user FOREIGN KEY (tenant_id, user_id) REFERENCES users(tenant_id, id),
    CONSTRAINT fk_awe_user_roles_role FOREIGN KEY (tenant_id, role_id) REFERENCES roles(tenant_id, id)
);

-- 1.5 projects (10 columns)
CREATE TABLE projects (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id     BIGINT      NOT NULL REFERENCES tenants(id),
    code          TEXT        NOT NULL,
    name          TEXT        NOT NULL,
    registered_by BIGINT      NOT NULL,
    is_active     BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    description   TEXT,
    updated_by    BIGINT,
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_awe_company_modules_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_company_modules_tenant_code UNIQUE (tenant_id, code),
    CONSTRAINT fk_awe_company_modules_reg_by FOREIGN KEY (tenant_id, registered_by) REFERENCES users(tenant_id, id),
    CONSTRAINT fk_awe_company_modules_upd_by FOREIGN KEY (tenant_id, updated_by) REFERENCES users(tenant_id, id)
);

-- =============================================================================
-- 2. Activity Module — Definitions (1 table, 14 columns)
-- =============================================================================

-- 2.1 activity_defs (14 columns)
CREATE TABLE activity_defs (
    id                     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id              BIGINT      NOT NULL REFERENCES tenants(id),
    code                   TEXT        NOT NULL,
    version                INTEGER     NOT NULL CHECK (version > 0),
    name                   TEXT        NOT NULL,
    activity_type          TEXT        NOT NULL CHECK (activity_type IN ('STANDARD', 'TIMER')),
    sla_duration_minutes   INTEGER,
    module_id              BIGINT      NOT NULL,
    timer_duration_minutes INTEGER,
    allow_pause            BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    description            TEXT,
    is_active              BOOLEAN     NOT NULL DEFAULT TRUE,
    created_by             BIGINT      NOT NULL,
    CONSTRAINT uq_awe_activity_defs_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_activity_defs_tenant_id_module UNIQUE (tenant_id, id, module_id),
    CONSTRAINT uq_awe_activity_defs_code_ver UNIQUE (tenant_id, module_id, code, version),
    CONSTRAINT fk_awe_activity_defs_module FOREIGN KEY (tenant_id, module_id) REFERENCES projects(tenant_id, id),
    CONSTRAINT fk_awe_activity_defs_created_by FOREIGN KEY (tenant_id, created_by) REFERENCES users(tenant_id, id),
    CONSTRAINT chk_awe_activity_defs_type_rules CHECK (
        (activity_type = 'STANDARD' AND sla_duration_minutes IS NOT NULL AND sla_duration_minutes > 0 AND timer_duration_minutes IS NULL AND allow_pause = FALSE)
        OR
        (activity_type = 'TIMER' AND timer_duration_minutes IS NOT NULL AND timer_duration_minutes > 0 AND sla_duration_minutes IS NULL)
    )
);

-- =============================================================================
-- 3. Workflow Module (4 tables, 43 columns)
-- =============================================================================

-- 3.1 workflow_defs (12 columns)
CREATE TABLE workflow_defs (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id    BIGINT      NOT NULL REFERENCES tenants(id),
    code         TEXT        NOT NULL,
    version      INTEGER     NOT NULL CHECK (version > 0),
    name         TEXT        NOT NULL,
    status       TEXT        NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'RETIRED')),
    module_id    BIGINT      NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    description  TEXT,
    created_by   BIGINT      NOT NULL,
    published_by BIGINT,
    published_at TIMESTAMPTZ,
    CONSTRAINT uq_awe_workflow_defs_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_workflow_defs_tenant_id_module UNIQUE (tenant_id, id, module_id),
    CONSTRAINT uq_awe_workflow_defs_code_ver UNIQUE (tenant_id, module_id, code, version),
    CONSTRAINT fk_awe_workflow_defs_module FOREIGN KEY (tenant_id, module_id) REFERENCES projects(tenant_id, id),
    CONSTRAINT fk_awe_workflow_defs_created_by FOREIGN KEY (tenant_id, created_by) REFERENCES users(tenant_id, id),
    CONSTRAINT fk_awe_workflow_defs_published_by FOREIGN KEY (tenant_id, published_by) REFERENCES users(tenant_id, id),
    CONSTRAINT chk_awe_workflow_defs_publish CHECK (
        (status = 'DRAFT' AND published_at IS NULL AND published_by IS NULL)
        OR (status IN ('PUBLISHED', 'RETIRED') AND published_at IS NOT NULL AND published_by IS NOT NULL)
    )
);

-- 3.2 workflow_steps (10 columns)
CREATE TABLE workflow_steps (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id       BIGINT      NOT NULL REFERENCES tenants(id),
    workflow_def_id BIGINT      NOT NULL,
    activity_def_id BIGINT      NOT NULL,
    step_code       TEXT        NOT NULL,
    is_start        BOOLEAN     NOT NULL DEFAULT FALSE,
    is_end          BOOLEAN     NOT NULL DEFAULT FALSE,
    next_step_id    BIGINT,
    module_id       BIGINT      NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_awe_workflow_steps_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_workflow_steps_wf_id UNIQUE (tenant_id, workflow_def_id, id),
    CONSTRAINT uq_awe_workflow_steps_code UNIQUE (tenant_id, workflow_def_id, step_code),
    CONSTRAINT uq_awe_workflow_steps_next UNIQUE (tenant_id, workflow_def_id, next_step_id),
    CONSTRAINT fk_awe_workflow_steps_wf_mod FOREIGN KEY (tenant_id, workflow_def_id, module_id) REFERENCES workflow_defs(tenant_id, id, module_id),
    CONSTRAINT fk_awe_workflow_steps_act_mod FOREIGN KEY (tenant_id, activity_def_id, module_id) REFERENCES activity_defs(tenant_id, id, module_id),
    CONSTRAINT fk_awe_workflow_steps_next FOREIGN KEY (tenant_id, workflow_def_id, next_step_id) REFERENCES workflow_steps(tenant_id, workflow_def_id, id) DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT chk_awe_workflow_steps_end_next CHECK (is_end = (next_step_id IS NULL) AND next_step_id IS DISTINCT FROM id)
);
CREATE UNIQUE INDEX uq_awe_workflow_steps_one_start ON workflow_steps(tenant_id, workflow_def_id) WHERE is_start;
CREATE UNIQUE INDEX uq_awe_workflow_steps_one_end   ON workflow_steps(tenant_id, workflow_def_id) WHERE is_end;

-- 3.3 workflow_instances (12 columns)
CREATE TABLE workflow_instances (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id           BIGINT      NOT NULL REFERENCES tenants(id),
    workflow_def_id     BIGINT      NOT NULL,
    business_ref        TEXT        NOT NULL,
    request_key         TEXT        NOT NULL,
    status              TEXT        NOT NULL DEFAULT 'RUNNING' CHECK (status IN ('RUNNING', 'COMPLETED', 'CANCELLED', 'FAILED')),
    started_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    ended_at            TIMESTAMPTZ,
    published_by        BIGINT      NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    cancellation_reason TEXT,
    cancelled_by        BIGINT,
    CONSTRAINT uq_awe_workflow_instances_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_workflow_instances_id_def UNIQUE (tenant_id, id, workflow_def_id),
    CONSTRAINT uq_awe_workflow_instances_req_key UNIQUE (tenant_id, request_key),
    CONSTRAINT fk_awe_workflow_instances_def FOREIGN KEY (tenant_id, workflow_def_id) REFERENCES workflow_defs(tenant_id, id),
    CONSTRAINT fk_awe_workflow_instances_pub_by FOREIGN KEY (tenant_id, published_by) REFERENCES users(tenant_id, id),
    CONSTRAINT fk_awe_workflow_instances_can_by FOREIGN KEY (tenant_id, cancelled_by) REFERENCES users(tenant_id, id),
    CONSTRAINT chk_awe_workflow_instances_dates CHECK (
        (status = 'RUNNING') = (ended_at IS NULL)
        AND (ended_at IS NULL OR ended_at >= started_at)
    ),
    CONSTRAINT chk_awe_workflow_instances_cancel CHECK (
        (status = 'CANCELLED' AND cancelled_by IS NOT NULL AND cancellation_reason IS NOT NULL AND btrim(cancellation_reason) <> '')
        OR (status <> 'CANCELLED' AND cancelled_by IS NULL AND cancellation_reason IS NULL)
    )
);
CREATE INDEX ix_awe_workflow_instances_dashboard ON workflow_instances(tenant_id, status, started_at);

-- 3.4 sequence_changes (9 columns)
CREATE TABLE sequence_changes (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id            BIGINT      NOT NULL REFERENCES tenants(id),
    workflow_instance_id BIGINT      NOT NULL,
    revision             INTEGER     NOT NULL CHECK (revision > 0),
    old_order            BIGINT[]    NOT NULL,
    new_order            BIGINT[]    NOT NULL,
    reason               TEXT        NOT NULL CHECK (btrim(reason) <> ''),
    changed_by           BIGINT      NOT NULL,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_awe_sequence_changes_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_sequence_changes_rev UNIQUE (tenant_id, workflow_instance_id, revision),
    CONSTRAINT fk_awe_sequence_changes_wf FOREIGN KEY (tenant_id, workflow_instance_id) REFERENCES workflow_instances(tenant_id, id),
    CONSTRAINT fk_awe_sequence_changes_by FOREIGN KEY (tenant_id, changed_by) REFERENCES users(tenant_id, id)
);

-- =============================================================================
-- 2. Activity Module — Execution, Updates, Reviews, Attachments (4 tables, 52 columns)
-- =============================================================================

-- 2.2 activity_instances (18 columns)
CREATE TABLE activity_instances (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id            BIGINT      NOT NULL REFERENCES tenants(id),
    workflow_instance_id BIGINT      NOT NULL,
    workflow_def_id      BIGINT      NOT NULL,
    step_id              BIGINT      NOT NULL,
    assignee_id          BIGINT,
    status               TEXT        NOT NULL DEFAULT 'UPCOMING' CHECK (
        status IN (
            'UPCOMING', 'READY', 'IN_PROGRESS', 'PAUSED', 'IN_REVIEW',
            'CHANGES_REQUESTED', 'APPROVED', 'COMPLETED', 'CANCELLED', 'FAILED'
        )
    ),
    started_at           TIMESTAMPTZ,
    due_at               TIMESTAMPTZ,
    resolved_at          TIMESTAMPTZ,
    completed_at         TIMESTAMPTZ,
    run_position         INTEGER     NOT NULL CHECK (run_position > 0),
    assigned_by          BIGINT,
    confirmed_by         BIGINT,
    confirmed_at         TIMESTAMPTZ,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    priority             SMALLINT    NOT NULL DEFAULT 2 CHECK (priority BETWEEN 1 AND 4),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_awe_activity_instances_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_activity_instances_id_step UNIQUE (tenant_id, id, step_id),
    CONSTRAINT uq_awe_activity_instances_wf_step UNIQUE (tenant_id, workflow_instance_id, step_id),
    CONSTRAINT uq_awe_activity_instances_wf_pos UNIQUE (tenant_id, workflow_instance_id, run_position) DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT fk_awe_activity_instances_wf FOREIGN KEY (tenant_id, workflow_instance_id, workflow_def_id) REFERENCES workflow_instances(tenant_id, id, workflow_def_id),
    CONSTRAINT fk_awe_activity_instances_step FOREIGN KEY (tenant_id, workflow_def_id, step_id) REFERENCES workflow_steps(tenant_id, workflow_def_id, id),
    CONSTRAINT fk_awe_activity_instances_assignee FOREIGN KEY (tenant_id, assignee_id) REFERENCES users(tenant_id, id),
    CONSTRAINT fk_awe_activity_instances_assigned_by FOREIGN KEY (tenant_id, assigned_by) REFERENCES users(tenant_id, id),
    CONSTRAINT fk_awe_activity_instances_confirmed_by FOREIGN KEY (tenant_id, confirmed_by) REFERENCES users(tenant_id, id),
    CONSTRAINT chk_awe_activity_instances_started CHECK (
        status NOT IN ('IN_PROGRESS', 'PAUSED', 'IN_REVIEW', 'CHANGES_REQUESTED', 'APPROVED', 'COMPLETED')
        OR (started_at IS NOT NULL AND assignee_id IS NOT NULL)
    ),
    CONSTRAINT chk_awe_activity_instances_completed CHECK (
        (status = 'COMPLETED') = (completed_at IS NOT NULL)
        AND (completed_at IS NULL OR completed_at >= started_at)
    ),
    CONSTRAINT chk_awe_activity_instances_confirmed CHECK (
        (confirmed_by IS NULL) = (confirmed_at IS NULL)
        AND (status <> 'COMPLETED' OR (confirmed_by IS NOT NULL AND confirmed_at IS NOT NULL))
    ),
    CONSTRAINT chk_awe_activity_instances_due CHECK (due_at IS NULL OR (started_at IS NOT NULL AND due_at > started_at)),
    CONSTRAINT chk_awe_activity_instances_resolved CHECK (resolved_at IS NULL OR (started_at IS NOT NULL AND resolved_at >= started_at))
);
CREATE UNIQUE INDEX uq_awe_activity_instances_one_current
    ON activity_instances(tenant_id, workflow_instance_id)
    WHERE status IN ('READY', 'IN_PROGRESS', 'PAUSED', 'IN_REVIEW', 'CHANGES_REQUESTED', 'APPROVED');
CREATE INDEX ix_awe_activity_instances_assignee_queue
    ON activity_instances(tenant_id, assignee_id, status);
CREATE INDEX ix_awe_activity_instances_due_queue
    ON activity_instances(tenant_id, due_at)
    WHERE resolved_at IS NULL AND status IN ('IN_PROGRESS', 'CHANGES_REQUESTED');

-- 2.3 activity_updates (12 columns)
CREATE TABLE activity_updates (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id            BIGINT      NOT NULL REFERENCES tenants(id),
    activity_instance_id BIGINT      NOT NULL,
    employee_id          BIGINT      NOT NULL,
    update_type          TEXT        NOT NULL CHECK (update_type IN ('PROGRESS', 'BLOCKER')),
    percent_done         SMALLINT    CHECK (percent_done BETWEEN 0 AND 100),
    description          TEXT        NOT NULL CHECK (btrim(description) <> ''),
    severity             TEXT        CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    resolved_by          BIGINT,
    resolved_at          TIMESTAMPTZ,
    resolution           TEXT,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_awe_activity_updates_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT fk_awe_activity_updates_act FOREIGN KEY (tenant_id, activity_instance_id) REFERENCES activity_instances(tenant_id, id),
    CONSTRAINT fk_awe_activity_updates_emp FOREIGN KEY (tenant_id, employee_id) REFERENCES users(tenant_id, id),
    CONSTRAINT fk_awe_activity_updates_res_by FOREIGN KEY (tenant_id, resolved_by) REFERENCES users(tenant_id, id),
    CONSTRAINT chk_awe_activity_updates_type_rules CHECK (
        (update_type = 'PROGRESS' AND percent_done IS NOT NULL AND severity IS NULL AND resolved_by IS NULL AND resolved_at IS NULL AND resolution IS NULL)
        OR
        (update_type = 'BLOCKER' AND percent_done IS NULL AND severity IS NOT NULL AND (
            (resolved_by IS NULL AND resolved_at IS NULL AND resolution IS NULL)
            OR
            (resolved_by IS NOT NULL AND resolved_at IS NOT NULL AND resolution IS NOT NULL AND btrim(resolution) <> '' AND resolved_at >= created_at)
        ))
    )
);
CREATE INDEX ix_awe_activity_updates_timeline ON activity_updates(tenant_id, activity_instance_id, created_at, id);
CREATE INDEX ix_awe_activity_updates_open_blockers ON activity_updates(tenant_id, activity_instance_id) WHERE update_type = 'BLOCKER' AND resolved_at IS NULL;

-- 2.4 activity_reviews (12 columns)
CREATE TABLE activity_reviews (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id            BIGINT      NOT NULL REFERENCES tenants(id),
    activity_instance_id BIGINT      NOT NULL,
    attempt_no           INTEGER     NOT NULL CHECK (attempt_no > 0),
    submitted_by         BIGINT      NOT NULL,
    submission_note      TEXT,
    submitted_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    decision             TEXT        NOT NULL DEFAULT 'PENDING' CHECK (decision IN ('PENDING', 'APPROVED', 'REJECTED')),
    reviewed_by          BIGINT,
    reviewed_at          TIMESTAMPTZ,
    remarks              TEXT,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_awe_activity_reviews_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_activity_reviews_id_act UNIQUE (tenant_id, id, activity_instance_id),
    CONSTRAINT uq_awe_activity_reviews_attempt UNIQUE (tenant_id, activity_instance_id, attempt_no),
    CONSTRAINT fk_awe_activity_reviews_act FOREIGN KEY (tenant_id, activity_instance_id) REFERENCES activity_instances(tenant_id, id),
    CONSTRAINT fk_awe_activity_reviews_sub_by FOREIGN KEY (tenant_id, submitted_by) REFERENCES users(tenant_id, id),
    CONSTRAINT fk_awe_activity_reviews_rev_by FOREIGN KEY (tenant_id, reviewed_by) REFERENCES users(tenant_id, id),
    CONSTRAINT chk_awe_activity_reviews_decision CHECK (
        (decision = 'PENDING' AND reviewed_by IS NULL AND reviewed_at IS NULL)
        OR (decision = 'APPROVED' AND reviewed_by IS NOT NULL AND reviewed_at IS NOT NULL AND reviewed_at >= submitted_at)
        OR (decision = 'REJECTED' AND reviewed_by IS NOT NULL AND reviewed_at IS NOT NULL AND reviewed_at >= submitted_at AND remarks IS NOT NULL AND btrim(remarks) <> '')
    )
);
CREATE UNIQUE INDEX uq_awe_activity_reviews_one_pending_or_approved
    ON activity_reviews(tenant_id, activity_instance_id)
    WHERE decision IN ('PENDING', 'APPROVED');

-- 2.5 activity_attachments (10 columns)
CREATE TABLE activity_attachments (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id            BIGINT      NOT NULL REFERENCES tenants(id),
    activity_instance_id BIGINT      NOT NULL,
    review_id            BIGINT,
    file_name            TEXT        NOT NULL CHECK (btrim(file_name) <> ''),
    file_path            TEXT        NOT NULL CHECK (btrim(file_path) <> ''),
    file_type            TEXT        NOT NULL CHECK (btrim(file_type) <> ''),
    file_size            BIGINT      NOT NULL CHECK (file_size > 0),
    uploaded_by          BIGINT      NOT NULL,
    uploaded_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_awe_activity_attachments_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT fk_awe_activity_attachments_act FOREIGN KEY (tenant_id, activity_instance_id) REFERENCES activity_instances(tenant_id, id),
    CONSTRAINT fk_awe_activity_attachments_review FOREIGN KEY (tenant_id, review_id, activity_instance_id) REFERENCES activity_reviews(tenant_id, id, activity_instance_id),
    CONSTRAINT fk_awe_activity_attachments_up_by FOREIGN KEY (tenant_id, uploaded_by) REFERENCES users(tenant_id, id)
);

-- =============================================================================
-- 4. Timer Module (1 table, 7 columns)
-- =============================================================================

-- 4.1 timer_sessions (7 columns)
CREATE TABLE timer_sessions (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id            BIGINT      NOT NULL REFERENCES tenants(id),
    activity_instance_id BIGINT      NOT NULL,
    session_started_at   TIMESTAMPTZ NOT NULL,
    session_ended_at     TIMESTAMPTZ,
    end_reason           TEXT        CHECK (end_reason IN ('PAUSE', 'STOP', 'CANCEL')),
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_awe_timer_sessions_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT fk_awe_timer_sessions_act FOREIGN KEY (tenant_id, activity_instance_id) REFERENCES activity_instances(tenant_id, id),
    CONSTRAINT chk_awe_timer_sessions_end CHECK (
        (session_ended_at IS NULL) = (end_reason IS NULL)
        AND (session_ended_at IS NULL OR session_ended_at >= session_started_at)
    ),
    CONSTRAINT ex_awe_timer_sessions_no_overlap EXCLUDE USING gist (
        tenant_id WITH =,
        activity_instance_id WITH =,
        tstzrange(session_started_at, session_ended_at, '[)') WITH &&
    )
);
CREATE UNIQUE INDEX uq_awe_timer_sessions_one_open
    ON timer_sessions(tenant_id, activity_instance_id)
    WHERE session_ended_at IS NULL;
CREATE INDEX ix_awe_timer_sessions_history
    ON timer_sessions(tenant_id, activity_instance_id, session_started_at);

-- =============================================================================
-- 5. Escalation Module (4 tables, 39 columns)
-- =============================================================================

-- 5.1 escalation_rules (12 columns)
CREATE TABLE escalation_rules (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id             BIGINT      NOT NULL REFERENCES tenants(id),
    step_id               BIGINT      NOT NULL,
    escalation_level      INTEGER     NOT NULL CHECK (escalation_level > 0),
    threshold_minutes     INTEGER     NOT NULL CHECK (threshold_minutes > 0),
    comparison            TEXT        NOT NULL CHECK (comparison IN ('GT', 'GTE')),
    send_email            BOOLEAN     NOT NULL DEFAULT TRUE,
    send_in_app           BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    response_wait_minutes INTEGER     NOT NULL CHECK (response_wait_minutes > 0),
    final_wait_minutes    INTEGER     CHECK (final_wait_minutes IS NULL OR final_wait_minutes > 0),
    is_active             BOOLEAN     NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_awe_escalation_rules_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_escalation_rules_step_lvl UNIQUE (tenant_id, step_id, escalation_level),
    CONSTRAINT uq_awe_escalation_rules_id_step_lvl UNIQUE (tenant_id, id, step_id, escalation_level),
    CONSTRAINT fk_awe_escalation_rules_step FOREIGN KEY (tenant_id, step_id) REFERENCES workflow_steps(tenant_id, id),
    CONSTRAINT chk_awe_escalation_rules_channel CHECK (send_email OR send_in_app)
);

-- 5.2 escalation_role_mapping (7 columns)
CREATE TABLE escalation_role_mapping (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id          BIGINT      NOT NULL REFERENCES tenants(id),
    escalation_rule_id BIGINT      NOT NULL,
    role_id            BIGINT      NOT NULL,
    recipient_type     TEXT        NOT NULL CHECK (recipient_type IN ('PRIMARY', 'SECONDARY')),
    is_active          BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_awe_esc_role_map_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_esc_role_map_rule_role UNIQUE (tenant_id, escalation_rule_id, role_id),
    CONSTRAINT fk_awe_esc_role_map_rule FOREIGN KEY (tenant_id, escalation_rule_id) REFERENCES escalation_rules(tenant_id, id),
    CONSTRAINT fk_awe_esc_role_map_role FOREIGN KEY (tenant_id, role_id) REFERENCES roles(tenant_id, id)
);

-- 5.3 escalation_logs (12 columns)
CREATE TABLE escalation_logs (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id             BIGINT      NOT NULL REFERENCES tenants(id),
    activity_instance_id  BIGINT      NOT NULL,
    step_id               BIGINT      NOT NULL,
    rule_id               BIGINT      NOT NULL,
    escalation_level      INTEGER     NOT NULL CHECK (escalation_level > 0),
    triggered_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    response_due_at       TIMESTAMPTZ NOT NULL,
    final_escalated_at    TIMESTAMPTZ,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    secondary_notified_at TIMESTAMPTZ,
    final_due_at          TIMESTAMPTZ,
    CONSTRAINT uq_awe_escalation_logs_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_escalation_logs_act_lvl UNIQUE (tenant_id, activity_instance_id, escalation_level),
    CONSTRAINT fk_awe_escalation_logs_act_step FOREIGN KEY (tenant_id, activity_instance_id, step_id) REFERENCES activity_instances(tenant_id, id, step_id),
    CONSTRAINT fk_awe_escalation_logs_rule FOREIGN KEY (tenant_id, rule_id, step_id, escalation_level) REFERENCES escalation_rules(tenant_id, id, step_id, escalation_level),
    CONSTRAINT chk_awe_escalation_logs_due CHECK (response_due_at >= triggered_at),
    CONSTRAINT chk_awe_escalation_logs_final_due CHECK (final_due_at IS NULL OR final_due_at >= response_due_at)
);
CREATE INDEX ix_awe_escalation_logs_resp_due ON escalation_logs(tenant_id, response_due_at) WHERE secondary_notified_at IS NULL;
CREATE INDEX ix_awe_escalation_logs_final_due ON escalation_logs(tenant_id, final_due_at) WHERE final_due_at IS NOT NULL AND final_escalated_at IS NULL;

-- 5.4 escalation_responses (8 columns)
CREATE TABLE escalation_responses (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id         BIGINT      NOT NULL REFERENCES tenants(id),
    escalation_log_id BIGINT      NOT NULL,
    responder_id      BIGINT      NOT NULL,
    response_type     TEXT        NOT NULL CHECK (response_type IN ('ACKNOWLEDGED', 'RESOLVED')),
    responded_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    remarks           TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_awe_escalation_responses_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_escalation_responses_dedup UNIQUE (tenant_id, escalation_log_id, responder_id, response_type),
    CONSTRAINT fk_awe_escalation_responses_log FOREIGN KEY (tenant_id, escalation_log_id) REFERENCES escalation_logs(tenant_id, id),
    CONSTRAINT fk_awe_escalation_responses_user FOREIGN KEY (tenant_id, responder_id) REFERENCES users(tenant_id, id)
);

-- =============================================================================
-- 6. Notification Module (3 tables, 38 columns)
-- =============================================================================

-- 6.1 notification_templates (9 columns)
CREATE TABLE notification_templates (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id        BIGINT      NOT NULL REFERENCES tenants(id),
    code             TEXT        NOT NULL,
    channel          TEXT        NOT NULL CHECK (channel IN ('EMAIL', 'IN_APP')),
    subject_template TEXT,
    body_template    TEXT        NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_active        BOOLEAN     NOT NULL DEFAULT TRUE,
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_awe_notif_templates_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_notif_templates_code_ch UNIQUE (tenant_id, code, channel),
    CONSTRAINT uq_awe_notif_templates_id_ch UNIQUE (tenant_id, id, channel)
);

-- 6.3 notifications (20 columns)
CREATE TABLE notifications (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id            BIGINT      NOT NULL REFERENCES tenants(id),
    escalation_log_id    BIGINT,
    template_id          BIGINT,
    recipient_id         BIGINT      NOT NULL,
    channel              TEXT        NOT NULL CHECK (channel IN ('EMAIL', 'IN_APP')),
    subject              TEXT,
    body                 TEXT        NOT NULL,
    status               TEXT        NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'SENDING', 'SENT', 'FAILED', 'CANCELLED')),
    next_attempt_at      TIMESTAMPTZ,
    sent_at              TIMESTAMPTZ,
    read_at              TIMESTAMPTZ,
    event_type           TEXT        NOT NULL,
    event_key            TEXT        NOT NULL,
    activity_instance_id BIGINT,
    sequence_change_id   BIGINT,
    review_id            BIGINT,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    recipient_type       TEXT        CHECK (recipient_type IS NULL OR recipient_type IN ('PRIMARY', 'SECONDARY', 'ADMIN')),
    max_attempts         INTEGER     NOT NULL DEFAULT 3 CHECK (max_attempts > 0),
    CONSTRAINT uq_awe_notifications_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_notifications_event_dedup UNIQUE (tenant_id, event_type, event_key, recipient_id, channel),
    CONSTRAINT fk_awe_notifications_esc_log FOREIGN KEY (tenant_id, escalation_log_id) REFERENCES escalation_logs(tenant_id, id),
    CONSTRAINT fk_awe_notifications_template FOREIGN KEY (tenant_id, template_id, channel) REFERENCES notification_templates(tenant_id, id, channel),
    CONSTRAINT fk_awe_notifications_recipient FOREIGN KEY (tenant_id, recipient_id) REFERENCES users(tenant_id, id),
    CONSTRAINT fk_awe_notifications_act FOREIGN KEY (tenant_id, activity_instance_id) REFERENCES activity_instances(tenant_id, id),
    CONSTRAINT fk_awe_notifications_seq FOREIGN KEY (tenant_id, sequence_change_id) REFERENCES sequence_changes(tenant_id, id),
    CONSTRAINT fk_awe_notifications_review FOREIGN KEY (tenant_id, review_id) REFERENCES activity_reviews(tenant_id, id),
    CONSTRAINT chk_awe_notifications_sent CHECK ((status = 'SENT') = (sent_at IS NOT NULL)),
    CONSTRAINT chk_awe_notifications_read CHECK (read_at IS NULL OR (channel = 'IN_APP' AND status = 'SENT' AND read_at >= sent_at)),
    CONSTRAINT chk_awe_notifications_esc_link CHECK (
        event_type NOT IN ('ESCALATION', 'FINAL_ADMIN') OR escalation_log_id IS NOT NULL
    )
);
CREATE INDEX ix_awe_notifications_pending ON notifications(tenant_id, status, next_attempt_at);
CREATE INDEX ix_awe_notifications_inbox ON notifications(tenant_id, recipient_id, read_at) WHERE channel = 'IN_APP';

-- 6.2 notification_logs (9 columns)
CREATE TABLE notification_logs (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id       BIGINT      NOT NULL REFERENCES tenants(id),
    notification_id BIGINT      NOT NULL,
    attempt_no      INTEGER     NOT NULL CHECK (attempt_no > 0),
    attempted_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    outcome         TEXT        NOT NULL CHECK (outcome IN ('SENT', 'FAILED')),
    provider_ref    TEXT,
    error_detail    TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_awe_notification_logs_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_awe_notification_logs_attempt UNIQUE (tenant_id, notification_id, attempt_no),
    CONSTRAINT fk_awe_notification_logs_notif FOREIGN KEY (tenant_id, notification_id) REFERENCES notifications(tenant_id, id)
);

-- =============================================================================
-- 7. Audit Management (1 table, 11 columns)
-- =============================================================================

-- 7.1 audit_logs (11 columns)
CREATE TABLE audit_logs (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id    BIGINT      NOT NULL REFERENCES tenants(id),
    table_name   TEXT        NOT NULL CHECK (
        table_name IN (
            'tenants', 'users', 'roles', 'user_roles', 'projects',
            'activity_defs', 'activity_instances', 'activity_updates', 'activity_reviews',
            'activity_attachments', 'workflow_defs', 'workflow_steps', 'workflow_instances',
            'sequence_changes', 'timer_sessions', 'escalation_rules', 'escalation_role_mapping',
            'escalation_logs', 'escalation_responses', 'notification_templates',
            'notifications', 'notification_logs'
        )
    ),
    record_id    BIGINT      NOT NULL,
    action_type  TEXT        NOT NULL CHECK (action_type IN ('INSERT', 'UPDATE', 'DELETE')),
    event_type   TEXT        NOT NULL,
    reason       TEXT,
    old_data     JSONB,
    new_data     JSONB,
    performed_by BIGINT,
    performed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_awe_audit_logs_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT fk_awe_audit_logs_performed_by FOREIGN KEY (tenant_id, performed_by) REFERENCES users(tenant_id, id),
    CONSTRAINT chk_awe_audit_logs_payload CHECK (
        (action_type = 'INSERT' AND old_data IS NULL AND new_data IS NOT NULL)
        OR (action_type = 'UPDATE' AND old_data IS NOT NULL AND new_data IS NOT NULL)
        OR (action_type = 'DELETE' AND old_data IS NOT NULL AND new_data IS NULL)
    ),
    CONSTRAINT chk_awe_audit_logs_reassign_reason CHECK (
        event_type <> 'REASSIGNMENT' OR (reason IS NOT NULL AND btrim(reason) <> '')
    )
);
CREATE INDEX ix_awe_audit_logs_lookup ON audit_logs(tenant_id, table_name, record_id, event_type, performed_at);
