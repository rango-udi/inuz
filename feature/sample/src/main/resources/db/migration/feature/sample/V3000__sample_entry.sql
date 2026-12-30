CREATE TABLE sample_entry (
    id uuid PRIMARY KEY, tenant_id varchar(128) NOT NULL CHECK(length(tenant_id)>0), owner_id uuid NOT NULL,
    title varchar(200) NOT NULL CHECK(length(trim(title))>0), body varchar(2000) NOT NULL, parent_id uuid,
    created_at timestamptz NOT NULL, updated_at timestamptz NOT NULL, lock_counter bigint NOT NULL, deleted_at timestamptz,
    UNIQUE(tenant_id,id), FOREIGN KEY(tenant_id,parent_id) REFERENCES sample_entry(tenant_id,id)
);
CREATE INDEX sample_entry_listing_idx ON sample_entry(tenant_id,owner_id,id) WHERE deleted_at IS NULL;
ALTER TABLE sample_entry ENABLE ROW LEVEL SECURITY;
ALTER TABLE sample_entry FORCE ROW LEVEL SECURITY;
CREATE POLICY sample_tenant ON sample_entry
    USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), ''))
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), ''));
GRANT SELECT, INSERT, UPDATE ON sample_entry TO "${appRole}";
