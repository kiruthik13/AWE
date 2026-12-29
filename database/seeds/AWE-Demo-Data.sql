-- =============================================================================
-- AWE Rich Demo Seed Data (Non-destructive, Idempotent)
-- Adds realistic modules, users, workflows, running/completed instances,
-- progress updates, blockers, pending reviews, timer sessions, and notifications.
-- Safe to run on top of existing ACME data.
-- =============================================================================

DO $$
DECLARE
    v_tenant_id     BIGINT;
    v_admin_id      BIGINT;
    v_arun_id       BIGINT;
    v_meera_id      BIGINT;
    v_vikram_id     BIGINT;
    v_kavitha_id    BIGINT;
    v_karthik_id    BIGINT;
    v_divya_id      BIGINT;
    v_role_emp      BIGINT;
    v_role_lead     BIGINT;
    v_mod_inv       BIGINT;
    v_mod_po        BIGINT;
    v_mod_hr        BIGINT;
    v_wf_inv        BIGINT;
    v_inv_s1        BIGINT;
    v_inv_s2        BIGINT;
    v_inv_s3        BIGINT;
    v_act_po1       BIGINT;
    v_act_po2       BIGINT;
    v_act_po3       BIGINT;
    v_wf_po         BIGINT;
    v_po_s1         BIGINT;
    v_po_s2         BIGINT;
    v_po_s3         BIGINT;
    v_inst_id       BIGINT;
    v_ai1           BIGINT;
    v_ai2           BIGINT;
    v_ai3           BIGINT;
    v_rev_id        BIGINT;
BEGIN
    SELECT id INTO v_tenant_id FROM tenants WHERE tenant_code = 'ACME';
    IF v_tenant_id IS NULL THEN
        RAISE EXCEPTION 'Tenant ACME not found. Run AWE-Dev-Seed.sql first.';
    END IF;

    PERFORM set_config('app.current_tenant_id', v_tenant_id::text, true);

    SELECT id INTO v_admin_id   FROM users WHERE tenant_id = v_tenant_id AND subject_ref = 'admin-01';
    SELECT id INTO v_arun_id    FROM users WHERE tenant_id = v_tenant_id AND subject_ref = 'emp-01';
    SELECT id INTO v_meera_id   FROM users WHERE tenant_id = v_tenant_id AND subject_ref = 'emp-02';
    SELECT id INTO v_vikram_id  FROM users WHERE tenant_id = v_tenant_id AND subject_ref = 'lead-01';
    SELECT id INTO v_kavitha_id FROM users WHERE tenant_id = v_tenant_id AND subject_ref = 'mgr-01';
    SELECT id INTO v_role_emp   FROM roles WHERE tenant_id = v_tenant_id AND role_code = 'EMPLOYEE';
    SELECT id INTO v_role_lead  FROM roles WHERE tenant_id = v_tenant_id AND role_code = 'TEAM_LEAD';

    -- Additional demo users
    INSERT INTO users (tenant_id, subject_ref, display_name, email, is_active)
    VALUES (v_tenant_id, 'emp-03', 'Karthik Raj', 'karthik.raj@acme.local', TRUE)
    ON CONFLICT (tenant_id, subject_ref) DO UPDATE SET display_name = EXCLUDED.display_name
    RETURNING id INTO v_karthik_id;

    INSERT INTO users (tenant_id, subject_ref, display_name, email, is_active)
    VALUES (v_tenant_id, 'emp-04', 'Divya S', 'divya.s@acme.local', TRUE)
    ON CONFLICT (tenant_id, subject_ref) DO UPDATE SET display_name = EXCLUDED.display_name
    RETURNING id INTO v_divya_id;

    INSERT INTO user_roles (tenant_id, user_id, role_id) VALUES
        (v_tenant_id, v_karthik_id, v_role_emp),
        (v_tenant_id, v_divya_id, v_role_emp),
        (v_tenant_id, v_divya_id, v_role_lead)
    ON CONFLICT (tenant_id, user_id, role_id) DO NOTHING;

    -- Additional modules
    SELECT id INTO v_mod_inv FROM projects WHERE tenant_id = v_tenant_id AND code = 'INVOICE';

    INSERT INTO projects (tenant_id, code, name, description, registered_by)
    VALUES (v_tenant_id, 'PURCHASE', 'Purchase Management', 'Purchase requisition, vendor quotes, and PO release', v_admin_id)
    ON CONFLICT (tenant_id, code) DO UPDATE SET name = EXCLUDED.name
    RETURNING id INTO v_mod_po;

    INSERT INTO projects (tenant_id, code, name, description, registered_by)
    VALUES (v_tenant_id, 'HR', 'Employee Management', 'Onboarding, document verification, and exit clearance', v_admin_id)
    ON CONFLICT (tenant_id, code) DO UPDATE SET name = EXCLUDED.name
    RETURNING id INTO v_mod_hr;

    -- Existing Invoice Approval workflow & steps
    SELECT id INTO v_wf_inv FROM workflow_defs WHERE tenant_id = v_tenant_id AND code = 'INVOICE_APPROVAL' AND version = 1 LIMIT 1;
    SELECT id INTO v_inv_s1 FROM workflow_steps WHERE workflow_def_id = v_wf_inv AND step_code = 'A1';
    SELECT id INTO v_inv_s2 FROM workflow_steps WHERE workflow_def_id = v_wf_inv AND step_code = 'A2';
    SELECT id INTO v_inv_s3 FROM workflow_steps WHERE workflow_def_id = v_wf_inv AND step_code = 'A3';

    -- Purchase Order activities & published workflow
    INSERT INTO activity_defs (tenant_id, module_id, code, version, name, activity_type, sla_duration_minutes, allow_pause, description, created_by)
    VALUES (v_tenant_id, v_mod_po, 'PO_VENDOR_QUOTE', 1, 'Collect Vendor Quotes', 'STANDARD', 120, FALSE, 'Obtain minimum 3 competitive quotes from approved vendors.', v_admin_id)
    ON CONFLICT (tenant_id, module_id, code, version) DO UPDATE SET name = EXCLUDED.name
    RETURNING id INTO v_act_po1;

    INSERT INTO activity_defs (tenant_id, module_id, code, version, name, activity_type, sla_duration_minutes, allow_pause, description, created_by)
    VALUES (v_tenant_id, v_mod_po, 'PO_BUDGET_CHECK', 1, 'Budget & Cost Verification', 'STANDARD', 90, FALSE, 'Validate purchase value against department budget allocation.', v_admin_id)
    ON CONFLICT (tenant_id, module_id, code, version) DO UPDATE SET name = EXCLUDED.name
    RETURNING id INTO v_act_po2;

    INSERT INTO activity_defs (tenant_id, module_id, code, version, name, activity_type, sla_duration_minutes, allow_pause, description, created_by)
    VALUES (v_tenant_id, v_mod_po, 'PO_ISSUE_ORDER', 1, 'Issue Purchase Order', 'STANDARD', 60, FALSE, 'Release signed PO PDF to vendor and record delivery schedule.', v_admin_id)
    ON CONFLICT (tenant_id, module_id, code, version) DO UPDATE SET name = EXCLUDED.name
    RETURNING id INTO v_act_po3;

    INSERT INTO workflow_defs (tenant_id, module_id, code, version, name, status, description, created_by, published_by, published_at)
    VALUES (v_tenant_id, v_mod_po, 'PO_APPROVAL', 1, 'Purchase Order Approval', 'PUBLISHED', '3-step purchase requisition to vendor PO issuance', v_admin_id, v_admin_id, now() - interval '2 days')
    ON CONFLICT (tenant_id, module_id, code, version) DO UPDATE SET name = EXCLUDED.name
    RETURNING id INTO v_wf_po;

    IF NOT EXISTS (SELECT 1 FROM workflow_steps WHERE workflow_def_id = v_wf_po) THEN
        INSERT INTO workflow_steps (tenant_id, module_id, workflow_def_id, step_code, activity_def_id, is_start, is_end, next_step_id)
        VALUES (v_tenant_id, v_mod_po, v_wf_po, 'P3', v_act_po3, FALSE, TRUE, NULL)
        RETURNING id INTO v_po_s3;

        INSERT INTO workflow_steps (tenant_id, module_id, workflow_def_id, step_code, activity_def_id, is_start, is_end, next_step_id)
        VALUES (v_tenant_id, v_mod_po, v_wf_po, 'P2', v_act_po2, FALSE, FALSE, v_po_s3)
        RETURNING id INTO v_po_s2;

        INSERT INTO workflow_steps (tenant_id, module_id, workflow_def_id, step_code, activity_def_id, is_start, is_end, next_step_id)
        VALUES (v_tenant_id, v_mod_po, v_wf_po, 'P1', v_act_po1, TRUE, FALSE, v_po_s2)
        RETURNING id INTO v_po_s1;
    ELSE
        SELECT id INTO v_po_s1 FROM workflow_steps WHERE workflow_def_id = v_wf_po AND step_code = 'P1';
        SELECT id INTO v_po_s2 FROM workflow_steps WHERE workflow_def_id = v_wf_po AND step_code = 'P2';
        SELECT id INTO v_po_s3 FROM workflow_steps WHERE workflow_def_id = v_wf_po AND step_code = 'P3';
    END IF;

    -- -------------------------------------------------------------------------
    -- RUN 1: INV-2026-204 (RUNNING, A1 IN_PROGRESS with progress + open blocker)
    -- -------------------------------------------------------------------------
    IF NOT EXISTS (SELECT 1 FROM workflow_instances WHERE tenant_id = v_tenant_id AND request_key = 'demo-inv-2026-204') THEN
        INSERT INTO workflow_instances (tenant_id, workflow_def_id, business_ref, request_key, status, published_by, started_at)
        VALUES (v_tenant_id, v_wf_inv, 'INV-2026-204', 'demo-inv-2026-204', 'RUNNING', v_admin_id, now() - interval '3 hours')
        RETURNING id INTO v_inst_id;

        INSERT INTO activity_instances (tenant_id, workflow_instance_id, workflow_def_id, step_id, run_position, status, assignee_id, assigned_by, priority, started_at, due_at)
        VALUES (v_tenant_id, v_inst_id, v_wf_inv, v_inv_s1, 1, 'IN_PROGRESS', v_meera_id, v_admin_id, 2, now() - interval '2 hours', now() + interval '4 hours')
        RETURNING id INTO v_ai1;

        INSERT INTO activity_instances (tenant_id, workflow_instance_id, workflow_def_id, step_id, run_position, status, assignee_id, assigned_by, priority)
        VALUES (v_tenant_id, v_inst_id, v_wf_inv, v_inv_s2, 2, 'UPCOMING', v_arun_id, v_admin_id, 2)
        RETURNING id INTO v_ai2;

        INSERT INTO activity_instances (tenant_id, workflow_instance_id, workflow_def_id, step_id, run_position, status, assignee_id, assigned_by, priority)
        VALUES (v_tenant_id, v_inst_id, v_wf_inv, v_inv_s3, 3, 'UPCOMING', v_kavitha_id, v_admin_id, 2)
        RETURNING id INTO v_ai3;

        INSERT INTO activity_updates (tenant_id, activity_instance_id, employee_id, update_type, percent_done, description, created_at)
        VALUES (v_tenant_id, v_ai1, v_meera_id, 'PROGRESS', 60, 'Verified PO number and vendor GSTIN; awaiting updated HSN breakdown.', now() - interval '45 minutes');

        INSERT INTO activity_updates (tenant_id, activity_instance_id, employee_id, update_type, severity, description, created_at)
        VALUES (v_tenant_id, v_ai1, v_meera_id, 'BLOCKER', 'HIGH', 'Vendor invoice tax rate differs from PO line item (18% vs 12%).', now() - interval '20 minutes');

        INSERT INTO notifications (tenant_id, recipient_id, activity_instance_id, channel, event_type, event_key, subject, body, status, sent_at)
        VALUES (v_tenant_id, v_meera_id, v_ai1, 'IN_APP', 'ACTIVITY_ASSIGNED', 'demo-notif-inv204-a1', 'Activity Assigned: INV-2026-204', 'You have been assigned A1 — Verify Invoice Details for INV-2026-204.', 'SENT', now() - interval '2 hours');
    END IF;

    -- -------------------------------------------------------------------------
    -- RUN 2: INV-2026-198 (COMPLETED — all 3 steps completed with approval)
    -- -------------------------------------------------------------------------
    IF NOT EXISTS (SELECT 1 FROM workflow_instances WHERE tenant_id = v_tenant_id AND request_key = 'demo-inv-2026-198') THEN
        INSERT INTO workflow_instances (tenant_id, workflow_def_id, business_ref, request_key, status, published_by, started_at, ended_at)
        VALUES (v_tenant_id, v_wf_inv, 'INV-2026-198', 'demo-inv-2026-198', 'COMPLETED', v_admin_id, now() - interval '2 days', now() - interval '1 day')
        RETURNING id INTO v_inst_id;

        INSERT INTO activity_instances (tenant_id, workflow_instance_id, workflow_def_id, step_id, run_position, status, assignee_id, assigned_by, confirmed_by, priority, started_at, resolved_at, completed_at, confirmed_at)
        VALUES (v_tenant_id, v_inst_id, v_wf_inv, v_inv_s1, 1, 'COMPLETED', v_arun_id, v_admin_id, v_arun_id, 2, now() - interval '2 days', now() - interval '41 hours', now() - interval '40 hours', now() - interval '40 hours')
        RETURNING id INTO v_ai1;

        INSERT INTO activity_instances (tenant_id, workflow_instance_id, workflow_def_id, step_id, run_position, status, assignee_id, assigned_by, confirmed_by, priority, started_at, resolved_at, completed_at, confirmed_at)
        VALUES (v_tenant_id, v_inst_id, v_wf_inv, v_inv_s2, 2, 'COMPLETED', v_meera_id, v_admin_id, v_meera_id, 2, now() - interval '40 hours', now() - interval '33 hours', now() - interval '32 hours', now() - interval '32 hours')
        RETURNING id INTO v_ai2;

        INSERT INTO activity_instances (tenant_id, workflow_instance_id, workflow_def_id, step_id, run_position, status, assignee_id, assigned_by, confirmed_by, priority, started_at, resolved_at, completed_at, confirmed_at)
        VALUES (v_tenant_id, v_inst_id, v_wf_inv, v_inv_s3, 3, 'COMPLETED', v_karthik_id, v_admin_id, v_karthik_id, 2, now() - interval '32 hours', now() - interval '25 hours', now() - interval '1 day', now() - interval '1 day')
        RETURNING id INTO v_ai3;

        INSERT INTO activity_reviews (tenant_id, activity_instance_id, attempt_no, submitted_by, submission_note, decision, reviewed_by, remarks, submitted_at, reviewed_at)
        VALUES (v_tenant_id, v_ai1, 1, v_arun_id, 'All line items matched GRN.', 'APPROVED', v_admin_id, 'Verified and approved.', now() - interval '42 hours', now() - interval '41 hours');
    END IF;

    -- -------------------------------------------------------------------------
    -- RUN 3: PO-2026-042 (RUNNING, P2 IN_REVIEW waiting for Admin approval)
    -- -------------------------------------------------------------------------
    IF NOT EXISTS (SELECT 1 FROM workflow_instances WHERE tenant_id = v_tenant_id AND request_key = 'demo-po-2026-042') THEN
        INSERT INTO workflow_instances (tenant_id, workflow_def_id, business_ref, request_key, status, published_by, started_at)
        VALUES (v_tenant_id, v_wf_po, 'PO-2026-042', 'demo-po-2026-042', 'RUNNING', v_admin_id, now() - interval '5 hours')
        RETURNING id INTO v_inst_id;

        INSERT INTO activity_instances (tenant_id, workflow_instance_id, workflow_def_id, step_id, run_position, status, assignee_id, assigned_by, confirmed_by, priority, started_at, resolved_at, completed_at, confirmed_at)
        VALUES (v_tenant_id, v_inst_id, v_wf_po, v_po_s1, 1, 'COMPLETED', v_divya_id, v_admin_id, v_divya_id, 2, now() - interval '5 hours', now() - interval '3 hours 10 minutes', now() - interval '3 hours', now() - interval '3 hours')
        RETURNING id INTO v_ai1;

        INSERT INTO activity_instances (tenant_id, workflow_instance_id, workflow_def_id, step_id, run_position, status, assignee_id, assigned_by, priority, started_at, due_at)
        VALUES (v_tenant_id, v_inst_id, v_wf_po, v_po_s2, 2, 'IN_REVIEW', v_arun_id, v_admin_id, 1, now() - interval '3 hours', now() + interval '2 hours')
        RETURNING id INTO v_ai2;

        INSERT INTO activity_instances (tenant_id, workflow_instance_id, workflow_def_id, step_id, run_position, status, assignee_id, assigned_by, priority)
        VALUES (v_tenant_id, v_inst_id, v_wf_po, v_po_s3, 3, 'UPCOMING', v_karthik_id, v_admin_id, 2)
        RETURNING id INTO v_ai3;

        INSERT INTO activity_reviews (tenant_id, activity_instance_id, attempt_no, submitted_by, submission_note, decision, submitted_at)
        VALUES (v_tenant_id, v_ai2, 1, v_arun_id, 'Budget verified against Q4 IT hardware allocation. Ready for approval.', 'PENDING', now() - interval '35 minutes')
        RETURNING id INTO v_rev_id;

        INSERT INTO activity_updates (tenant_id, activity_instance_id, employee_id, update_type, percent_done, description, created_at)
        VALUES (v_tenant_id, v_ai2, v_arun_id, 'PROGRESS', 100, 'Budget verified against Q4 IT hardware allocation. Ready for approval.', now() - interval '35 minutes');

        INSERT INTO notifications (tenant_id, recipient_id, activity_instance_id, review_id, channel, event_type, event_key, subject, body, status, sent_at)
        VALUES (v_tenant_id, v_admin_id, v_ai2, v_rev_id, 'IN_APP', 'REVIEW_SUBMITTED', 'demo-notif-po042-p2', 'Review Pending: PO-2026-042', 'Arun Kumar submitted P2 — Budget & Cost Verification for review.', 'SENT', now() - interval '35 minutes');
    END IF;

    -- -------------------------------------------------------------------------
    -- RUN 4: INV-2026-209 (RUNNING, A2 TIMER activity actively running!)
    -- -------------------------------------------------------------------------
    IF NOT EXISTS (SELECT 1 FROM workflow_instances WHERE tenant_id = v_tenant_id AND request_key = 'demo-inv-2026-209') THEN
        INSERT INTO workflow_instances (tenant_id, workflow_def_id, business_ref, request_key, status, published_by, started_at)
        VALUES (v_tenant_id, v_wf_inv, 'INV-2026-209', 'demo-inv-2026-209', 'RUNNING', v_admin_id, now() - interval '90 minutes')
        RETURNING id INTO v_inst_id;

        INSERT INTO activity_instances (tenant_id, workflow_instance_id, workflow_def_id, step_id, run_position, status, assignee_id, assigned_by, confirmed_by, priority, started_at, resolved_at, completed_at, confirmed_at)
        VALUES (v_tenant_id, v_inst_id, v_wf_inv, v_inv_s1, 1, 'COMPLETED', v_karthik_id, v_admin_id, v_karthik_id, 2, now() - interval '90 minutes', now() - interval '55 minutes', now() - interval '50 minutes', now() - interval '50 minutes')
        RETURNING id INTO v_ai1;

        INSERT INTO activity_instances (tenant_id, workflow_instance_id, workflow_def_id, step_id, run_position, status, assignee_id, assigned_by, priority, started_at, due_at)
        VALUES (v_tenant_id, v_inst_id, v_wf_inv, v_inv_s2, 2, 'IN_PROGRESS', v_meera_id, v_admin_id, 2, now() - interval '25 minutes', now() + interval '2 hours')
        RETURNING id INTO v_ai2;

        INSERT INTO activity_instances (tenant_id, workflow_instance_id, workflow_def_id, step_id, run_position, status, assignee_id, assigned_by, priority)
        VALUES (v_tenant_id, v_inst_id, v_wf_inv, v_inv_s3, 3, 'UPCOMING', v_divya_id, v_admin_id, 2)
        RETURNING id INTO v_ai3;

        INSERT INTO timer_sessions (tenant_id, activity_instance_id, session_started_at)
        VALUES (v_tenant_id, v_ai2, now() - interval '25 minutes');

        INSERT INTO notifications (tenant_id, recipient_id, activity_instance_id, channel, event_type, event_key, subject, body, status, sent_at)
        VALUES (v_tenant_id, v_meera_id, v_ai2, 'IN_APP', 'ACTIVITY_ASSIGNED', 'demo-notif-inv209-a2', 'Timer Started: INV-2026-209', 'Active timer running for A2 — Line-Item Reconciliation.', 'SENT', now() - interval '25 minutes');
    END IF;
END $$;
