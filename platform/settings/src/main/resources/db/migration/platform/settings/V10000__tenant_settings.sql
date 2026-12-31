-- Tenant application values are separate from installation settings and secrets.
-- A null override retains its version as a reset marker; runtime has no DELETE privilege.
CREATE TABLE tenant_settings (
    -- Stable UUIDv7 audit resource identity, retained across resets.
    id uuid PRIMARY KEY,
    -- Verified organization; a real IAM tenant must exist.
    tenant_id varchar(128) NOT NULL REFERENCES iam_tenant(id),
    -- Literal code-registered key; uniqueness is tenant-local.
    setting_key varchar(128) NOT NULL CHECK (setting_key ~ '^[a-z][a-z0-9-]*([.][a-z][a-z0-9-]*)+$'),
    -- Null is a persistent reset marker, not an empty STRING override.
    setting_value text CHECK (setting_value IS NULL OR octet_length(setting_value) <= 4096),
    -- Incremented on successful CAS; runtime cannot delete the retained row.
    lock_counter bigint NOT NULL CHECK (lock_counter > 0),
    UNIQUE(tenant_id,setting_key)
);
ALTER TABLE tenant_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE tenant_settings FORCE ROW LEVEL SECURITY;
CREATE POLICY tenant_setting_scope ON tenant_settings
    USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), ''))
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), ''));
GRANT SELECT, INSERT, UPDATE ON tenant_settings TO "${appRole}";
