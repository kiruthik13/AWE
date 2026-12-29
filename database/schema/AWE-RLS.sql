-- =============================================================================
-- AWE (Activity Workflow Engine) — PostgreSQL Row-Level Security (RLS) Policies
-- Requires transaction/connection context:
--   SET LOCAL app.current_tenant_id = '<tenant_id>';
-- For trusted system/background bootstrap across tenants, connect with a
-- role that has BYPASSRLS (or explicitly set app.current_tenant_id per tenant).
-- =============================================================================

CREATE OR REPLACE FUNCTION awe_current_tenant_id() RETURNS BIGINT AS $$
BEGIN
    RETURN NULLIF(current_setting('app.current_tenant_id', true), '')::BIGINT;
END;
$$ LANGUAGE plpgsql STABLE;

-- Tenant master table: isolated by id
ALTER TABLE tenants ENABLE ROW LEVEL SECURITY;
ALTER TABLE tenants FORCE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS awe_tenants_isolation ON tenants;
CREATE POLICY awe_tenants_isolation ON tenants
    USING (id = awe_current_tenant_id() OR (awe_current_tenant_id() IS NULL AND is_active = TRUE))
    WITH CHECK (id = awe_current_tenant_id());

-- All 22 tenant-owned business tables: isolated by tenant_id
DO $$
DECLARE
    tbl TEXT;
    tables TEXT[] := ARRAY[
        'users',
        'roles',
        'user_roles',
        'projects',
        'activity_defs',
        'activity_instances',
        'activity_updates',
        'activity_reviews',
        'activity_attachments',
        'workflow_defs',
        'workflow_steps',
        'workflow_instances',
        'sequence_changes',
        'timer_sessions',
        'escalation_rules',
        'escalation_role_mapping',
        'escalation_logs',
        'escalation_responses',
        'notification_templates',
        'notifications',
        'notification_logs',
        'audit_logs'
    ];
BEGIN
    FOREACH tbl IN ARRAY tables LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY;', tbl);
        EXECUTE format('ALTER TABLE %I FORCE ROW LEVEL SECURITY;', tbl);
        EXECUTE format('DROP POLICY IF EXISTS %I ON %I;', tbl || '_tenant_isolation', tbl);
        EXECUTE format(
            'CREATE POLICY %I ON %I USING (tenant_id = awe_current_tenant_id()) WITH CHECK (tenant_id = awe_current_tenant_id());',
            tbl || '_tenant_isolation',
            tbl
        );
    END LOOP;
END $$;
