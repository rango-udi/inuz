CREATE TABLE audit_log (
    event_id uuid PRIMARY KEY,
    tenant_id varchar(128) CHECK (tenant_id IS NULL OR length(tenant_id)>0),
    actor_id uuid NOT NULL,
    operation varchar(128) NOT NULL,
    resource_id uuid NOT NULL,
    occurred_at timestamptz NOT NULL
);
ALTER TABLE audit_log ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit_log FORCE ROW LEVEL SECURITY;
-- Global identity audit rows have no tenant and are visible only to the operator.
CREATE POLICY audit_tenant ON audit_log
    USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), ''))
    WITH CHECK (tenant_id IS NULL OR tenant_id = NULLIF(current_setting('app.tenant_id', true), ''));
GRANT SELECT, INSERT ON audit_log TO "${appRole}";
