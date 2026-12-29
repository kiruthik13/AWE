-- =============================================================================
-- AWE Development Seed Data (Realistic Invoice Management Scenario)
-- Idempotent dev seed for local testing. Do NOT run in production.
-- =============================================================================

INSERT INTO tenants (tenant_code, name, time_zone, is_active)
VALUES ('ACME', 'Acme Enterprise Pvt Ltd', 'Asia/Kolkata', TRUE)
ON CONFLICT (tenant_code) DO NOTHING;

DO $$
DECLARE
    v_tenant_id   BIGINT;
    v_admin_id    BIGINT;
    v_emp1_id     BIGINT;
    v_emp2_id     BIGINT;
    v_lead_id     BIGINT;
    v_mgr_id      BIGINT;
    v_role_admin  BIGINT;
    v_role_emp    BIGINT;
    v_role_lead   BIGINT;
    v_role_mgr    BIGINT;
    v_mod_inv     BIGINT;
    v_act1        BIGINT;
    v_act2        BIGINT;
    v_act3        BIGINT;
    v_wf_id       BIGINT;
    v_step1       BIGINT;
    v_step2       BIGINT;
    v_step3       BIGINT;
    v_rule1       BIGINT;
    v_rule2       BIGINT;
BEGIN
    SELECT id INTO v_tenant_id FROM tenants WHERE tenant_code = 'ACME';

    INSERT INTO users (tenant_id, subject_ref, display_name, email, is_active)
    VALUES (v_tenant_id, 'admin-01', 'Priya Nair', 'priya.admin@acme.local', TRUE)
    ON CONFLICT (tenant_id, subject_ref) DO UPDATE SET display_name = EXCLUDED.display_name
    RETURNING id INTO v_admin_id;

    INSERT INTO users (tenant_id, subject_ref, display_name, email, is_active)
    VALUES (v_tenant_id, 'emp-01', 'Arun Kumar', 'arun.kumar@acme.local', TRUE)
    ON CONFLICT (tenant_id, subject_ref) DO UPDATE SET display_name = EXCLUDED.display_name
    RETURNING id INTO v_emp1_id;

    INSERT INTO users (tenant_id, subject_ref, display_name, email, is_active)
    VALUES (v_tenant_id, 'emp-02', 'Meera Rao', 'meera.rao@acme.local', TRUE)
    ON CONFLICT (tenant_id, subject_ref) DO UPDATE SET display_name = EXCLUDED.display_name
    RETURNING id INTO v_emp2_id;

    INSERT INTO users (tenant_id, subject_ref, display_name, email, is_active)
    VALUES (v_tenant_id, 'lead-01', 'Vikram Menon', 'vikram.lead@acme.local', TRUE)
    ON CONFLICT (tenant_id, subject_ref) DO UPDATE SET display_name = EXCLUDED.display_name
    RETURNING id INTO v_lead_id;

    INSERT INTO users (tenant_id, subject_ref, display_name, email, is_active)
    VALUES (v_tenant_id, 'mgr-01', 'Kavitha Iyer', 'kavitha.mgr@acme.local', TRUE)
    ON CONFLICT (tenant_id, subject_ref) DO UPDATE SET display_name = EXCLUDED.display_name
    RETURNING id INTO v_mgr_id;

    -- Dynamic company roles
    INSERT INTO roles (tenant_id, role_code, role_name, description) VALUES (v_tenant_id, 'ADMIN', 'Administrator', 'Full workflow & tenant administration') ON CONFLICT (tenant_id, role_code) DO UPDATE SET role_name = EXCLUDED.role_name RETURNING id INTO v_role_admin;
    INSERT INTO roles (tenant_id, role_code, role_name, description) VALUES (v_tenant_id, 'EMPLOYEE', 'Employee', 'Executes assigned activities') ON CONFLICT (tenant_id, role_code) DO UPDATE SET role_name = EXCLUDED.role_name RETURNING id INTO v_role_emp;
    INSERT INTO roles (tenant_id, role_code, role_name, description) VALUES (v_tenant_id, 'TEAM_LEAD', 'Team Lead', 'Level 1 primary escalation owner') ON CONFLICT (tenant_id, role_code) DO UPDATE SET role_name = EXCLUDED.role_name RETURNING id INTO v_role_lead;
    INSERT INTO roles (tenant_id, role_code, role_name, description) VALUES (v_tenant_id, 'MANAGER', 'Finance Manager', 'Level 2 escalation & oversight') ON CONFLICT (tenant_id, role_code) DO UPDATE SET role_name = EXCLUDED.role_name RETURNING id INTO v_role_mgr;

    INSERT INTO user_roles (tenant_id, user_id, role_id) VALUES
        (v_tenant_id, v_admin_id, v_role_admin),
        (v_tenant_id, v_emp1_id, v_role_emp),
        (v_tenant_id, v_emp2_id, v_role_emp),
        (v_tenant_id, v_lead_id, v_role_lead),
        (v_tenant_id, v_mgr_id, v_role_mgr)
    ON CONFLICT (tenant_id, user_id, role_id) DO NOTHING;

    -- Business module
    INSERT INTO projects (tenant_id, code, name, description, registered_by)
    VALUES (v_tenant_id, 'INVOICE', 'Invoice Management', 'Vendor invoice verification, processing, and approval', v_admin_id)
    ON CONFLICT (tenant_id, code) DO UPDATE SET name = EXCLUDED.name
    RETURNING id INTO v_mod_inv;

    -- Activity definitions (STANDARD + TIMER)
    INSERT INTO activity_defs (tenant_id, module_id, code, version, name, activity_type, sla_duration_minutes, allow_pause, description, created_by)
    VALUES (v_tenant_id, v_mod_inv, 'INV_VERIFY', 1, 'Verify Invoice Details', 'STANDARD', 60, FALSE, 'Verify PO match, tax code, and vendor GST.', v_admin_id)
    ON CONFLICT (tenant_id, module_id, code, version) DO UPDATE SET name = EXCLUDED.name
    RETURNING id INTO v_act1;

    INSERT INTO activity_defs (tenant_id, module_id, code, version, name, activity_type, timer_duration_minutes, allow_pause, description, created_by)
    VALUES (v_tenant_id, v_mod_inv, 'INV_RECONCILE', 1, 'Line-Item Reconciliation', 'TIMER', 45, TRUE, 'Active stopwatch reconciliation against goods receipt note.', v_admin_id)
    ON CONFLICT (tenant_id, module_id, code, version) DO UPDATE SET name = EXCLUDED.name
    RETURNING id INTO v_act2;

    INSERT INTO activity_defs (tenant_id, module_id, code, version, name, activity_type, sla_duration_minutes, allow_pause, description, created_by)
    VALUES (v_tenant_id, v_mod_inv, 'INV_PAY_PREP', 1, 'Prepare Payment Voucher', 'STANDARD', 30, FALSE, 'Generate payment batch and attach bank confirmation.', v_admin_id)
    ON CONFLICT (tenant_id, module_id, code, version) DO UPDATE SET name = EXCLUDED.name
    RETURNING id INTO v_act3;

    -- Published workflow definition
    INSERT INTO workflow_defs (tenant_id, module_id, code, version, name, status, description, created_by, published_by, published_at)
    VALUES (v_tenant_id, v_mod_inv, 'INVOICE_APPROVAL', 1, 'Standard Invoice Approval', 'PUBLISHED', 'End-to-end 3-step invoice verification and payment prep', v_admin_id, v_admin_id, now())
    ON CONFLICT (tenant_id, module_id, code, version) DO UPDATE SET name = EXCLUDED.name
    RETURNING id INTO v_wf_id;

    -- Steps (idempotent check)
    IF NOT EXISTS (SELECT 1 FROM workflow_steps WHERE tenant_id = v_tenant_id AND workflow_def_id = v_wf_id) THEN
        -- Insert end-to-start so chk_awe_workflow_steps_end_next (is_end = (next_step_id IS NULL)) is satisfied on every INSERT
        INSERT INTO workflow_steps (tenant_id, workflow_def_id, activity_def_id, step_code, is_start, is_end, next_step_id, module_id)
        VALUES (v_tenant_id, v_wf_id, v_act3, 'A3', FALSE, TRUE, NULL, v_mod_inv) RETURNING id INTO v_step3;

        INSERT INTO workflow_steps (tenant_id, workflow_def_id, activity_def_id, step_code, is_start, is_end, next_step_id, module_id)
        VALUES (v_tenant_id, v_wf_id, v_act2, 'A2', FALSE, FALSE, v_step3, v_mod_inv) RETURNING id INTO v_step2;

        INSERT INTO workflow_steps (tenant_id, workflow_def_id, activity_def_id, step_code, is_start, is_end, next_step_id, module_id)
        VALUES (v_tenant_id, v_wf_id, v_act1, 'A1', TRUE, FALSE, v_step2, v_mod_inv) RETURNING id INTO v_step1;

        -- Dynamic Escalation Rules on A1
        INSERT INTO escalation_rules (tenant_id, step_id, escalation_level, threshold_minutes, comparison, send_email, send_in_app, response_wait_minutes, final_wait_minutes)
        VALUES (v_tenant_id, v_step1, 1, 30, 'GTE', TRUE, TRUE, 10, NULL) RETURNING id INTO v_rule1;

        INSERT INTO escalation_rules (tenant_id, step_id, escalation_level, threshold_minutes, comparison, send_email, send_in_app, response_wait_minutes, final_wait_minutes)
        VALUES (v_tenant_id, v_step1, 2, 60, 'GTE', TRUE, TRUE, 15, 20) RETURNING id INTO v_rule2;

        INSERT INTO escalation_role_mapping (tenant_id, escalation_rule_id, role_id, recipient_type) VALUES
            (v_tenant_id, v_rule1, v_role_lead, 'PRIMARY'),
            (v_tenant_id, v_rule1, v_role_mgr, 'SECONDARY'),
            (v_tenant_id, v_rule2, v_role_mgr, 'PRIMARY');
    END IF;

    -- Notification Templates
    INSERT INTO notification_templates (tenant_id, code, channel, subject_template, body_template) VALUES
        (v_tenant_id, 'ACTIVITY_ASSIGNED', 'IN_APP', 'Assigned: {step_code}', 'You have been assigned {activity_name} for {business_ref}.'),
        (v_tenant_id, 'ESCALATION_ALERT', 'EMAIL', 'SLA Escalation L{level}', 'Activity {activity_name} ({business_ref}) is overdue by {delay_minutes} minutes.')
    ON CONFLICT (tenant_id, code, channel) DO NOTHING;
END $$;
