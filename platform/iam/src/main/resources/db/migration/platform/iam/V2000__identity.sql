CREATE TABLE iam_user (id uuid PRIMARY KEY, username varchar(128) NOT NULL UNIQUE, password_hash varchar(255) NOT NULL, active boolean NOT NULL);
CREATE TABLE iam_tenant (id varchar(128) PRIMARY KEY CHECK (length(id)>0), active boolean NOT NULL);
CREATE TABLE iam_membership (
    tenant_id varchar(128) REFERENCES iam_tenant(id), user_id uuid REFERENCES iam_user(id), active boolean NOT NULL,
    PRIMARY KEY (tenant_id,user_id)
);
CREATE TABLE iam_role (tenant_id varchar(128) REFERENCES iam_tenant(id), name varchar(64), PRIMARY KEY(tenant_id,name));
CREATE TABLE iam_role_permission (
    tenant_id varchar(128), role_name varchar(64), permission varchar(128) NOT NULL,
    PRIMARY KEY(tenant_id,role_name,permission), FOREIGN KEY(tenant_id,role_name) REFERENCES iam_role(tenant_id,name)
);
CREATE TABLE iam_member_role (
    tenant_id varchar(128), user_id uuid, role_name varchar(64), PRIMARY KEY(tenant_id,user_id,role_name),
    FOREIGN KEY(tenant_id,user_id) REFERENCES iam_membership(tenant_id,user_id),
    FOREIGN KEY(tenant_id,role_name) REFERENCES iam_role(tenant_id,name)
);
CREATE TABLE iam_token_family (
    id uuid PRIMARY KEY, user_id uuid NOT NULL, tenant_id varchar(128) NOT NULL, expires_at timestamptz NOT NULL, revoked boolean NOT NULL,
    FOREIGN KEY(tenant_id,user_id) REFERENCES iam_membership(tenant_id,user_id)
);
CREATE TABLE iam_refresh_token (token_hash varchar(64) PRIMARY KEY, family_id uuid NOT NULL REFERENCES iam_token_family(id), used boolean NOT NULL);
CREATE INDEX iam_refresh_family_idx ON iam_refresh_token(family_id);
GRANT SELECT ON iam_tenant, iam_role, iam_role_permission TO "${appRole}";
GRANT SELECT, INSERT ON iam_user TO "${appRole}";
GRANT SELECT, INSERT, UPDATE ON iam_membership TO "${appRole}";
GRANT SELECT, INSERT, DELETE ON iam_member_role TO "${appRole}";
GRANT SELECT, INSERT, UPDATE ON iam_token_family, iam_refresh_token TO "${appRole}";
