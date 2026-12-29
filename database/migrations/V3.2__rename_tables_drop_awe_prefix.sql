-- =============================================================================
-- Migration V3.2: Remove 'awe_' prefix from all 23 business tables
-- and rename 'awe_company_modules' -> 'projects'.
-- Zero data loss: ALTER TABLE ... RENAME preserves all rows, FKs, indexes,
-- check constraints, exclusion constraints, triggers, and FORCE RLS policies.
-- =============================================================================

BEGIN;

ALTER TABLE IF EXISTS awe_tenants                 RENAME TO tenants;
ALTER TABLE IF EXISTS awe_users                   RENAME TO users;
ALTER TABLE IF EXISTS awe_roles                   RENAME TO roles;
ALTER TABLE IF EXISTS awe_user_roles              RENAME TO user_roles;
ALTER TABLE IF EXISTS awe_company_modules         RENAME TO projects;

ALTER TABLE IF EXISTS awe_activity_defs           RENAME TO activity_defs;
ALTER TABLE IF EXISTS awe_activity_instances      RENAME TO activity_instances;
ALTER TABLE IF EXISTS awe_activity_updates        RENAME TO activity_updates;
ALTER TABLE IF EXISTS awe_activity_reviews        RENAME TO activity_reviews;
ALTER TABLE IF EXISTS awe_activity_attachments    RENAME TO activity_attachments;

ALTER TABLE IF EXISTS awe_workflow_defs           RENAME TO workflow_defs;
ALTER TABLE IF EXISTS awe_workflow_steps          RENAME TO workflow_steps;
ALTER TABLE IF EXISTS awe_workflow_instances      RENAME TO workflow_instances;
ALTER TABLE IF EXISTS awe_sequence_changes        RENAME TO sequence_changes;

ALTER TABLE IF EXISTS awe_timer_sessions          RENAME TO timer_sessions;

ALTER TABLE IF EXISTS awe_escalation_rules        RENAME TO escalation_rules;
ALTER TABLE IF EXISTS awe_escalation_role_mapping RENAME TO escalation_role_mapping;
ALTER TABLE IF EXISTS awe_escalation_logs         RENAME TO escalation_logs;
ALTER TABLE IF EXISTS awe_escalation_responses    RENAME TO escalation_responses;

ALTER TABLE IF EXISTS awe_notification_templates  RENAME TO notification_templates;
ALTER TABLE IF EXISTS awe_notifications           RENAME TO notifications;
ALTER TABLE IF EXISTS awe_notification_logs       RENAME TO notification_logs;

ALTER TABLE IF EXISTS awe_audit_logs              RENAME TO audit_logs;

-- Update audit_logs table_name check constraint to accept clean table names
ALTER TABLE audit_logs DROP CONSTRAINT IF EXISTS awe_audit_logs_table_name_check;
UPDATE audit_logs SET table_name = 'projects' WHERE table_name = 'awe_company_modules';
UPDATE audit_logs SET table_name = regexp_replace(table_name, '^awe_', '') WHERE table_name LIKE 'awe_%';
ALTER TABLE audit_logs ADD CONSTRAINT audit_logs_table_name_check CHECK (
    table_name IN (
        'tenants', 'users', 'roles', 'user_roles', 'projects',
        'activity_defs', 'activity_instances', 'activity_updates', 'activity_reviews', 'activity_attachments',
        'workflow_defs', 'workflow_steps', 'workflow_instances', 'sequence_changes',
        'timer_sessions',
        'escalation_rules', 'escalation_role_mapping', 'escalation_logs', 'escalation_responses',
        'notification_templates', 'notifications', 'notification_logs',
        'audit_logs'
    )
);

COMMIT;
