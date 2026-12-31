"""Tenant-setting checks for the disposable native PostgreSQL fixture.

Called by platform_assertions.exercise, using its authenticated HTTP and SQL
helpers. Never use this module against a shared database: it changes settings,
permissions, RLS, table names and temporary audit triggers. The fixture owns
container cleanup and all credentials are synthetic.
"""
import concurrent.futures

# Stable public fields used to compare defaults, overrides and retained reset versions.
FIELDS = "key type value defaultValue version overridden"
# The sample module registers this code-owned BOOLEAN policy; clients cannot create definitions.
KEY = "sample.entries.create-enabled"


def exercise(gql, http, sql, login, single, restart):
    """Exercise live configuration, permission, isolation, CAS and rollback contracts.

    Helpers target the private fixture: gql returns parsed GraphQL JSON, http
    asserts HTTP status, sql runs disposable-container SQL, and login authenticates
    a synthetic fixture user. single selects fixed-tenant expectations; restart
    synchronously stops/starts the owned application with readiness waiting.
    Return completed check names for the parent fixture's result summary.
    """
    owner = login("owner-a", "tenant-a")["accessToken"]
    query = "query($key:String!){tenantSetting(key:$key){" + FIELDS + "}}"
    change = "mutation($input:SetTenantSettingInput!){setTenantSetting(input:$input){setting{" + FIELDS + "} userErrors{code message action}}}"
    reset = "mutation($input:ResetTenantSettingInput!){resetTenantSetting(input:$input){setting{" + FIELDS + "} userErrors{code message action}}}"
    create = "mutation{createSampleEntry(input:{title:\"settings-check\",body:\"synthetic\"}){entry{id} userErrors{code}}}"
    checks = []

    def read(token=owner):
        """Read the registered policy in the selected caller's tenant, asserting no top-level errors."""
        result = gql(query, token, {"key": KEY})
        assert "errors" not in result, result
        return result["data"]["tenantSetting"]

    def write(value, version, token=owner):
        """Submit a canonical override and return its payload for success/error assertions."""
        result = gql(change, token, {"input": {"key": KEY, "value": value, "version": version}})
        assert "errors" not in result, result
        return result["data"]["setTenantSetting"]

    def clear(version):
        """Reset using the owner's last-read version and require a successful payload."""
        result = gql(reset, owner, {"input": {"key": KEY, "version": version}})
        assert "errors" not in result, result
        payload = result["data"]["resetTenantSetting"]
        assert not payload["userErrors"], payload
        return payload["setting"]

    initial = read()
    assert initial == {"key": KEY, "type": "BOOLEAN", "value": "true", "defaultValue": "true", "version": 0, "overridden": False}
    listing = gql("{tenantSettings{" + FIELDS + "}}", owner)
    assert listing["data"]["tenantSettings"] == [initial]
    missing = gql(query, owner, {"key": "unknown.key"})
    assert missing["errors"][0]["extensions"]["code"] == "INUZ-TENANTSETTINGS-E0001"
    unknown = gql(change, owner, {"input": {"key": "unknown.key", "value": "true", "version": 0}})
    assert unknown["data"]["setTenantSetting"]["userErrors"][0]["code"] == "INUZ-TENANTSETTINGS-E0001"
    for value, version in (("TRUE", 0), ("false", -1), ("x" * 4097, 0)):
        assert write(value, version)["userErrors"][0]["code"] == "INUZ-TENANTSETTINGS-E0002"
    checks += ["tenant_setting_defaults", "registered_keys_only", "typed_setting_validation"]

    # A newly assigned viewer can read non-secret configuration but cannot change or reset it.
    password_result = http("/auth/register", {"username": "settings-reader", "password": "Synthetic-reader-password-123"})
    http("/iam/members", {"userId": password_result["id"], "role": "viewer"}, owner)
    # login() uses the fixture owner password, so authenticate this distinct synthetic password directly.
    reader = http("/auth/login", {"username": "settings-reader", "password": "Synthetic-reader-password-123", "tenantId": "tenant-a"})["accessToken"]
    assert read(reader)["value"] == "true"
    assert write("false", 0, reader)["userErrors"][0]["code"] == "INUZ-IAM-E0004"
    denied_reset = gql(reset, reader, {"input": {"key": KEY, "version": 0}})
    assert denied_reset["data"]["resetTenantSetting"]["userErrors"][0]["code"] == "INUZ-IAM-E0004"
    checks += ["tenant_setting_permissions"]

    changed = write("false", 0)
    assert not changed["userErrors"] and changed["setting"]["version"] == 1
    assert read()["value"] == "false" and read()["overridden"]
    identity = sql("select id from inuz.tenant_settings where tenant_id='tenant-a';").stdout.strip()
    assert identity.split("-")[2][0] == "7"
    before = sql("select count(*) from inuz.sample_entry;").stdout.strip()
    publications = sql("select count(*) from inuz.event_publication;").stdout.strip()
    disabled = gql(create, owner)["data"]["createSampleEntry"]
    assert disabled["userErrors"][0]["code"] == "INUZ-TENANTSETTINGS-E0003"
    assert sql("select count(*) from inuz.sample_entry;").stdout.strip() == before
    assert sql("select count(*) from inuz.event_publication;").stdout.strip() == publications
    localized = gql(change, owner, {"input": {"key": KEY, "value": "TRUE", "version": 1}}, "vi-VN")["data"]["setTenantSetting"]["userErrors"][0]
    english = write("TRUE", 1)["userErrors"][0]
    assert localized["code"] == english["code"] and localized["message"] != english["message"]
    checks += ["live_tenant_creation_policy", "disabled_creation_has_no_side_effects", "localized_setting_errors", "setting_uuid_v7"]

    if not single:
        other = login("owner-b", "tenant-b")["accessToken"]
        assert read(other)["value"] == "true" and read(other)["version"] == 0
        assert not gql(create, other)["data"]["createSampleEntry"]["userErrors"]
        assert not write("true", 0, other)["userErrors"]
        assert read()["value"] == "false" and read(other)["value"] == "true"
        checks += ["tenant_setting_isolation", "tenant_local_creation_policy"]
    assert sql("select count(*) from inuz.tenant_settings;", app=True).stdout.strip() == "0"
    scoped = sql("begin;select set_config('app.tenant_id','tenant-a',true);select count(*) from inuz.tenant_settings;commit;select count(*) from inuz.tenant_settings;", app=True)
    assert scoped.returncode == 0 and scoped.stdout.splitlines()[-1] == "0"
    cross = sql("begin;select set_config('app.tenant_id','tenant-a',true);insert into inuz.tenant_settings values(uuidv7(),'tenant-b','sample.cross-tenant','false',1);commit;", app=True)
    assert cross.returncode != 0
    assert sql("delete from inuz.tenant_settings;", app=True).returncode != 0
    assert sql("alter table inuz.tenant_settings disable row level security;", app=True).returncode != 0
    checks += ["tenant_setting_rls_read_write", "tenant_setting_no_delete", "tenant_setting_scope_cleanup"]

    assert write("true", 0)["userErrors"][0]["code"] == "INUZ-TENANTSETTINGS-W0001"

    def concurrent_write(_):
        """Race the same expected version; the unused executor index creates two independent requests."""
        return write("false", 1)

    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as executor:
        results = list(executor.map(concurrent_write, range(2)))
    assert sum(not result["userErrors"] for result in results) == 1
    assert sum(bool(result["userErrors"]) and result["userErrors"][0]["code"] == "INUZ-TENANTSETTINGS-W0001" for result in results) == 1
    restored = clear(2)
    assert restored["version"] == 3 and restored["value"] == "true" and not restored["overridden"]
    assert write("false", 0)["userErrors"][0]["code"] == "INUZ-TENANTSETTINGS-W0001"
    assert not gql(create, owner)["data"]["createSampleEntry"]["userErrors"]
    assert sql("select id from inuz.tenant_settings where tenant_id='tenant-a';").stdout.strip() == identity
    checks += ["setting_optimistic_lock", "concurrent_setting_writers", "setting_reset_prevents_aba", "setting_stable_audit_identity"]

    # A failed audit append must roll back the setting write on the same database transaction.
    count = sql("select count(*) from inuz.audit_log where operation like 'settings.value.%';").stdout.strip()
    ddl = "CREATE FUNCTION inuz.fixture_setting_audit_failure() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN RAISE EXCEPTION 'fixture audit failure'; RETURN NEW; END $$; CREATE TRIGGER fixture_setting_audit_failure BEFORE INSERT ON inuz.audit_log FOR EACH ROW WHEN (NEW.operation='settings.value.changed') EXECUTE FUNCTION inuz.fixture_setting_audit_failure();"
    assert sql(ddl).returncode == 0
    try:
        rejected = gql(change, owner, {"input": {"key": KEY, "value": "false", "version": 3}})
        assert "errors" in rejected
        assert read()["version"] == 3 and read()["value"] == "true"
        assert sql("select count(*) from inuz.audit_log where operation like 'settings.value.%';").stdout.strip() == count
    finally:
        assert sql("DROP TRIGGER fixture_setting_audit_failure ON inuz.audit_log;DROP FUNCTION inuz.fixture_setting_audit_failure();").returncode == 0
    checks += ["setting_and_audit_rollback"]

    assert not write("false", 3)["userErrors"]
    restart()
    assert read()["value"] == "false" and read()["version"] == 4
    assert gql(create, owner)["data"]["createSampleEntry"]["userErrors"][0]["code"] == "INUZ-TENANTSETTINGS-E0003"
    clear(4)
    checks += ["setting_persistence_after_restart"]

    assert sql("update inuz.tenant_settings set setting_value='invalid' where tenant_id='tenant-a';").returncode == 0
    try:
        broken = gql(query, owner, {"key": KEY})
        assert broken["errors"][0]["extensions"]["code"] == "INUZ-TENANTSETTINGS-E0002"
        invalid_create = gql(create, owner)["data"]["createSampleEntry"]
        assert invalid_create["userErrors"][0]["code"] == "INUZ-TENANTSETTINGS-E0002"
    finally:
        assert sql("update inuz.tenant_settings set setting_value=null where tenant_id='tenant-a';").returncode == 0
    checks += ["invalid_stored_setting_rejected"]

    assert sql("alter table inuz.tenant_settings disable row level security;").returncode == 0
    try:
        http("/graphql", {"query": "{foundationStatus}"}, owner, expected=503)
    finally:
        assert sql("alter table inuz.tenant_settings enable row level security;alter table inuz.tenant_settings force row level security;").returncode == 0
    assert sql("alter table inuz.tenant_settings rename to fixture_missing_setting;").returncode == 0
    try:
        http("/graphql", {"query": "{foundationStatus}"}, owner, expected=503)
    finally:
        assert sql("alter table inuz.fixture_missing_setting rename to tenant_settings;").returncode == 0
    assert read()["value"] == "true"
    checks += ["setting_rls_loss_rejects_work", "missing_setting_table_rejects_work"]
    return checks
