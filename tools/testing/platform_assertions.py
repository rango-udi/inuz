"""Destructive platform checks for the disposable native integration fixture.

Use through ``python3 tools/testing/native_smoke.py`` after building the sample
JAR. All credentials and data are synthetic. These checks create users, revoke
sessions, modify RLS and install temporary failure triggers; never call them
against a shared or production database. The caller owns container cleanup.
"""
import base64
import concurrent.futures
import json
import subprocess
import time
import urllib.error
import urllib.request
import uuid


def exercise(port, password, single, docker, container, environment, database_password,restart):
    """Check IAM, tenant isolation, sample mutations, audit and durable events.

    ``port`` is the loopback API port; ``password`` belongs to the pre-created
    owner-a/owner-b fixture users. ``single`` selects fixed-tenant expectations.
    ``docker`` is the client argument list, ``container`` the disposable database,
    and ``environment`` its subprocess environment. ``database_password`` belongs
    to the restricted inuz_app role. ``restart`` must synchronously stop and start
    the application with readiness waiting. Return a dictionary of check names
    and their count; assertion, HTTP and subprocess failures abort the fixture.
    The database must already be migrated and contain no sample entries.
    """
    base = f"http://127.0.0.1:{port}"
    checks = []

    def http(path, data, token=None, expected=200, headers=None):
        """POST fixture data, assert an allowed status and decode optional JSON.

        Dictionaries are encoded as JSON; bytes are sent unchanged. ``token``
        supplies a synthetic bearer credential and ``headers`` overrides default
        JSON headers. ``expected`` is one status or a tuple such as (200, 401).
        Read and close HTTP error responses too; an empty body returns None.
        """
        body = json.dumps(data).encode() if isinstance(data, dict) else data
        selected = {"Content-Type": "application/json"} | (headers or {})
        if token:
            selected["Authorization"] = "Bearer " + token
        request = urllib.request.Request(base + path, data=body, headers=selected)
        try:
            response = urllib.request.urlopen(request, timeout=35)
        except urllib.error.HTTPError as failure:
            response = failure
        with response:
            value = response.read()
            assert response.status in (expected if isinstance(expected,tuple) else (expected,)), (path, response.status, expected)
            return json.loads(value) if value else None

    def login(name, tenant, expected=200):
        """Authenticate a fixture user with the shared synthetic owner password.

        Return the parsed token pair for status 200, or the parsed error body
        when a rejection status is explicitly expected. Never print the result.
        """
        return http("/auth/login", {"username": name, "password": password, "tenantId": tenant}, expected=expected)

    def gql(query, token, variables=None, language="en", headers=None):
        """POST GraphQL with explicit bearer identity and an expected HTTP 200.

        GraphQL user errors remain in the returned JSON and must be asserted by
        the caller. Missing variables become an empty object; headers may
        override the requested error language for tenant-conflict checks.
        """
        return http("/graphql", {"query": query, "variables": variables or {}}, token,
                    headers={"Accept-Language": language} | (headers or {}))

    def sql(query, app=False):
        """Run SQL inside the disposable container and return captured results.

        For example, sql("select count(*) from inuz.sample_entry;", app=True)
        uses the restricted runtime role to test RLS. The default postgres role
        can install destructive fixture triggers. SQL errors are returned as
        nonzero exit codes for assertions; transport timeouts raise after 15s.
        """
        command = docker + ["exec", "-i"]
        if app:
            command += ["-e", "PGPASSWORD=" + database_password]
        command += [container, "psql", "-X", "-A", "-t", "-h", "127.0.0.1", "-U",
                    "inuz_app" if app else "postgres", "-p", "18722", "-d", "inuz_fixture",
                    "-v", "ON_ERROR_STOP=1"]
        return subprocess.run(command, env=environment, input=query, text=True, capture_output=True, timeout=15)

    alpha = login("owner-a", "tenant-a")
    beta = None if single else login("owner-b", "tenant-b")
    if single:
        login("owner-b", "tenant-b", expected=403)
    token = alpha["accessToken"]
    assert gql("{ foundationStatus }", token)["data"]["foundationStatus"] == "PLATFORM_FOUNDATION"
    http("/auth/login", {"username": "owner-a", "password": "incorrect-password", "tenantId": "tenant-a"}, expected=401)
    http("/graphql", {"query": "{ foundationStatus }"}, token, expected=403, headers={"X-Tenant-Id": "tenant-b"})
    # Altered signatures are rejected without returning library or key details.
    pieces = token.split("."); signature = bytearray(base64.urlsafe_b64decode(pieces[2] + "==")); signature[0] ^= 1
    tampered = ".".join(pieces[:2] + [base64.urlsafe_b64encode(signature).decode().rstrip("=")])
    http("/graphql", {"query": "{ foundationStatus }"}, tampered, expected=401)
    checks += ["password_authentication", "jwt_validation", "tenant_source_conflict", "single_tenant_guard" if single else "multi_tenant_login"]

    create = "mutation($input:CreateSampleEntryInput!){createSampleEntry(input:$input){entry{id title version createdAt} userErrors{code message}}}"
    def add(title, selected=token, parent=None):
        """Create a sample entry under the selected synthetic access token.

        Return the mutation payload including userErrors after rejecting top-level
        GraphQL errors. ``parent`` is an optional existing entry ID, used to test
        cross-tenant parent rejection. Entries persist in the disposable database.
        """
        result = gql(create, selected, {"input": {"title": title, "body": "synthetic", "parentId": parent}})
        assert "errors" not in result, result
        return result["data"]["createSampleEntry"]
    first = add("first"); assert not first["userErrors"], first
    entry = first["entry"]; entry_id = entry["id"]
    second = add("second"); assert not second["userErrors"]
    assert entry["createdAt"].endswith("Z")
    assert uuid.UUID(entry_id).version == 7
    assert add(" ")["userErrors"][0]["code"] == "INUZ-CORE-E0001"
    invalid_vi = gql(create, token, {"input": {"title": " ", "body": ""}}, "vi-VN")["data"]["createSampleEntry"]["userErrors"][0]
    invalid_en = gql(create, token, {"input": {"title": " ", "body": ""}}, "zz-ZZ")["data"]["createSampleEntry"]["userErrors"][0]
    assert invalid_vi["code"] == invalid_en["code"] and invalid_vi["message"] != invalid_en["message"]
    assert "errors" in gql("mutation{createSampleEntry(input:{body:\"missing title\"}){entry{id}}}", token)
    checks += ["orm_insert", "uuid_v7", "typed_input", "localized_errors"]

    listing = gql("{sampleEntries(first:1){edges{cursor node{id}} pageInfo{hasNextPage endCursor}}}", token)["data"]["sampleEntries"]
    assert len(listing["edges"]) == 1 and listing["pageInfo"]["hasNextPage"]
    cursor = listing["pageInfo"]["endCursor"]
    next_page = gql("query($after:String){sampleEntries(first:1,after:$after){edges{node{id}}}}", token, {"after": cursor})["data"]["sampleEntries"]
    assert next_page["edges"][0]["node"]["id"] != listing["edges"][0]["node"]["id"]
    assert "errors" in gql("{sampleEntries(first:101){edges{node{id}}}}", token)
    assert "errors" in gql("{sampleEntries(first:-1){edges{node{id}}}}", token)
    assert "errors" in gql("{sampleEntries(after:\"invalid\"){edges{node{id}}}}", token)
    if beta:
        assert gql("{sampleEntry(id:\"" + entry_id + "\"){id}}", beta["accessToken"])["data"]["sampleEntry"] is None
        assert add("cross-parent", beta["accessToken"], entry_id)["userErrors"][0]["code"] == "INUZ-CORE-W0002"
        assert "errors" in gql("query($after:String){sampleEntries(after:$after){edges{node{id}}}}", beta["accessToken"], {"after": cursor})
    checks += ["stable_pagination", "page_limits", "cursor_validation"]
    if beta:checks += ["cross_tenant_graphql","cross_tenant_cursor"]

    # Database RLS is exercised using the restricted runtime role, including SQL without a tenant predicate.
    assert sql("select count(*) from inuz.sample_entry;", app=True).stdout.strip() == "0"
    good = sql("begin; select set_config('app.tenant_id','tenant-a',true); select count(*) from inuz.sample_entry; commit;", app=True)
    assert good.returncode == 0 and "2" in good.stdout.splitlines()
    assert sql("select count(*) from inuz.sample_entry;", app=True).stdout.strip() == "0"
    denied = sql("begin; select set_config('app.tenant_id','tenant-b',true); insert into inuz.sample_entry(id,tenant_id,owner_id,title,body,created_at,updated_at,lock_counter) select '" + str(uuid.uuid4()) + "','tenant-a',id,'bad','',now(),now(),0 from inuz.iam_user limit 1; commit;", app=True)
    assert denied.returncode != 0
    assert sql("truncate inuz.sample_entry;", app=True).returncode != 0
    assert sql("alter table inuz.sample_entry disable row level security;", app=True).returncode != 0
    reused=sql("begin; select set_config('app.tenant_id','tenant-a',true); select count(*) from inuz.sample_entry; commit; select count(*) from inuz.sample_entry; begin; select set_config('app.tenant_id','tenant-b',true); select count(*) from inuz.sample_entry; commit; select count(*) from inuz.sample_entry;",app=True)
    assert reused.returncode==0 and reused.stdout.splitlines()[-1]=="0"
    cross_fk=sql("begin; select set_config('app.tenant_id','tenant-b',true); insert into inuz.sample_entry(id,tenant_id,owner_id,title,body,parent_id,created_at,updated_at,lock_counter) select '"+str(uuid.uuid4())+"','tenant-b',id,'bad-parent','','"+entry_id+"',now(),now(),0 from inuz.iam_user limit 1; commit;",app=True)
    assert cross_fk.returncode!=0 and "foreign key" in cross_fk.stderr.lower()
    checks += ["composite_tenant_foreign_key"]
    assert sql("alter table inuz.sample_entry disable row level security;").returncode==0
    http("/graphql",{"query":"{foundationStatus}"},token,expected=503)
    assert sql("alter table inuz.sample_entry enable row level security; alter table inuz.sample_entry force row level security;").returncode==0
    assert gql("{foundationStatus}",token)["data"]["foundationStatus"]=="PLATFORM_FOUNDATION"
    checks += ["missing_rls_rejects_new_work"]
    checks += ["postgresql_rls_read", "postgresql_rls_write", "transaction_context_cleanup", "restricted_schema_privileges"]

    update = "mutation($input:UpdateSampleEntryInput!){updateSampleEntry(input:$input){entry{id version} userErrors{code}}}"
    updated = gql(update, token, {"input": {"id": entry_id, "title": "changed", "body": "", "version": 0}})["data"]["updateSampleEntry"]
    assert updated["entry"]["version"] == 1
    stale = gql(update, token, {"input": {"id": entry_id, "title": "stale", "body": "", "version": 0}})["data"]["updateSampleEntry"]
    assert stale["userErrors"][0]["code"] == "INUZ-CORE-W0001"
    # Two overlapping writers with the same expected version must have exactly one success.
    def concurrent_update(n):
        """Submit writer n with expected version 1 to test a two-writer race."""
        return gql(update, token, {"input": {"id": entry_id, "title": "writer-"+str(n), "body": "", "version": 1}})["data"]["updateSampleEntry"]
    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as executor:
        writes = list(executor.map(concurrent_update, range(2)))
    assert sum(not result["userErrors"] for result in writes) == 1
    delete = "mutation($input:DeleteSampleEntryInput!){deleteSampleEntry(input:$input){entry{id} userErrors{code}}}"
    removed = gql(delete, token, {"input": {"id": entry_id, "version": 2}})["data"]["deleteSampleEntry"]
    assert not removed["userErrors"]
    assert gql("{sampleEntry(id:\""+entry_id+"\"){id}}", token)["data"]["sampleEntry"] is None
    assert sql("select count(*) from inuz.sample_entry where deleted_at is not null;").stdout.strip() == "1"
    assert sql("select count(*) from inuz.audit_log where operation='sample.entry.updated';").stdout.strip()=="2"
    assert sql("select count(*) from inuz.audit_log where operation='sample.entry.deleted';").stdout.strip()=="1"
    checks += ["mutation_audit_transactions"]
    checks += ["optimistic_lock", "concurrent_writers", "soft_delete"]

    # Account registration has no implicit tenant or role. Membership is assigned only by an authorized owner.
    for incomplete in ({}, {"userId": str(uuid.uuid4())}, {"role": "viewer"}):
        invalid = http("/iam/members", incomplete, token, expected=400)
        assert invalid["code"] == "INUZ-CORE-E0001"
    user = http("/auth/register", {"username": "viewer-a", "password": password})["id"]
    login("viewer-a", "tenant-a", expected=403)
    http("/iam/members", {"userId": user, "role": "viewer"}, token)
    viewer = login("viewer-a", "tenant-a")
    assert add("denied", viewer["accessToken"])["userErrors"][0]["code"] == "INUZ-IAM-E0004"
    http("/iam/members", {"userId": user, "role": "owner"}, viewer["accessToken"], expected=403)
    assert gql("{sampleEntry(id:\""+second["entry"]["id"]+"\"){id}}", viewer["accessToken"])["data"]["sampleEntry"] is None
    assert "errors" in gql("query($after:String){sampleEntries(after:$after){edges{node{id}}}}",viewer["accessToken"],{"after":cursor})
    assert sql("select count(*) from inuz.audit_log where tenant_id is null;").stdout.strip()=="1"
    assert sql("select count(*) from inuz.audit_log where tenant_id is null;",app=True).stdout.strip()=="0"
    checks += ["cursor_owner_scope","global_identity_audit"]
    http("/iam/members", {"userId":user,"role":"owner"},token)
    http("/iam/members", {"userId":user,"role":"viewer"},viewer["accessToken"])
    http("/iam/members", {"userId":user,"role":"owner"},viewer["accessToken"],expected=403)
    assert sql("update inuz.iam_membership set active=false where user_id='"+user+"';").returncode==0
    http("/graphql",{"query":"{foundationStatus}"},viewer["accessToken"],expected=401)
    checks += ["live_permission_changes","membership_revocation"]
    checks += ["registration_without_privileges", "membership_administration", "permission_checks", "resource_ownership"]

    rotated = http("/auth/refresh", {"refreshToken": alpha["refreshToken"]})
    http("/auth/refresh", {"refreshToken": alpha["refreshToken"]}, expected=401)
    http("/graphql", {"query": "{foundationStatus}"}, rotated["accessToken"], expected=401)
    http("/auth/refresh", {"refreshToken": rotated["refreshToken"]}, expected=401)
    parallel = login("owner-a", "tenant-a")
    def rotate_once(_):
        """Race one shared refresh token and return a token pair or None on 401.

        The unused executor index only schedules two calls. A losing request must
        report the refresh-replay code; replay also revokes the winning session.
        """
        result=http("/auth/refresh", {"refreshToken": parallel["refreshToken"]},expected=(200,401))
        if "code" in result:
            assert result["code"]=="INUZ-IAM-E0003"
            return None
        return result
    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as executor:
        rotations = list(executor.map(rotate_once, range(2)))
    assert sum(item is not None for item in rotations) == 1
    winner=next(item for item in rotations if item is not None)
    http("/graphql",{"query":"{foundationStatus}"},winner["accessToken"],expected=401)
    http("/auth/refresh",{"refreshToken":winner["refreshToken"]},expected=401)
    session = login("owner-a", "tenant-a")
    http("/auth/logout", {"refreshToken": session["refreshToken"]})
    http("/graphql", {"query": "{foundationStatus}"}, session["accessToken"], expected=401)
    checks += ["refresh_rotation", "refresh_replay_revokes_family", "concurrent_refresh", "logout_revocation"]

    # Publication completion and the independently committed audit row must both exist.
    for _ in range(100):
        result = sql("select count(*) from inuz.audit_log where operation='sample.entry.created';")
        pending = sql("select count(*) from inuz.event_publication where completion_date is null;")
        if result.stdout.strip() == "2" and pending.stdout.strip() == "0":
            break
        time.sleep(.1)
    else:
        raise AssertionError("Committed event delivery did not complete")
    assert sql("select count(*) from inuz.event_publication;").stdout.strip() == "2"
    assert sql("update inuz.audit_log set operation='bad';", app=True).returncode != 0
    # A deferred failure occurs after publishing but before commit: neither data nor publication may survive.
    ddl="CREATE FUNCTION inuz.fixture_commit_failure() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN RAISE EXCEPTION 'fixture deferred commit failure'; RETURN NEW; END $$; CREATE CONSTRAINT TRIGGER fixture_commit_failure AFTER INSERT ON inuz.sample_entry DEFERRABLE INITIALLY DEFERRED FOR EACH ROW WHEN (NEW.title='rollback-event') EXECUTE FUNCTION inuz.fixture_commit_failure();"
    assert sql(ddl).returncode==0
    fresh=login("owner-a","tenant-a")
    failed=gql(create,fresh["accessToken"],{"input":{"title":"rollback-event","body":""}})
    assert "errors" in failed
    assert sql("select count(*) from inuz.sample_entry where title='rollback-event';").stdout.strip()=="0"
    assert sql("select count(*) from inuz.event_publication;").stdout.strip()=="2"
    assert sql("select count(*) from inuz.in_app_notifications;").stdout.strip()=="2"
    assert sql("DROP TRIGGER fixture_commit_failure ON inuz.sample_entry; DROP FUNCTION inuz.fixture_commit_failure();").returncode==0
    # Replay the same trusted persisted events after restart; event IDs prevent a second audit row.
    assert sql("update inuz.event_publication set completion_date=null,status='PUBLISHED';").returncode==0
    restart()
    for _ in range(100):
        if sql("select count(*) from inuz.event_publication where completion_date is null;").stdout.strip()=="0":break
        time.sleep(.1)
    else:raise AssertionError("Outstanding event replay did not finish")
    assert sql("select count(*) from inuz.audit_log where operation='sample.entry.created';").stdout.strip()=="2"
    checks += ["durable_event_publication", "audit_append_only","event_publication_rollback","event_replay_after_restart"]
    # The database statement timeout prevents a deliberately slow insert from surviving cancellation.
    assert sql("CREATE FUNCTION inuz.fixture_slow_write() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN PERFORM pg_sleep(5); RETURN NEW; END $$; CREATE TRIGGER fixture_slow_write BEFORE INSERT ON inuz.sample_entry FOR EACH ROW WHEN (NEW.title='slow-write') EXECUTE FUNCTION inuz.fixture_slow_write();").returncode==0
    fresh=login("owner-a","tenant-a")
    slow=gql(create,fresh["accessToken"],{"input":{"title":"slow-write","body":""}})
    assert "errors" in slow and slow["errors"][0]["extensions"]["code"]=="INUZ-GRAPHQL-E0004"
    time.sleep(3)
    assert sql("select count(*) from inuz.sample_entry where title='slow-write';").stdout.strip()=="0"
    assert sql("DROP TRIGGER fixture_slow_write ON inuz.sample_entry; DROP FUNCTION inuz.fixture_slow_write();").returncode==0
    checks += ["query_deadline","database_statement_timeout"]
    session = login("owner-a", "tenant-a")
    http("/graphql", b"x" * 65537, session["accessToken"], expected=413)
    http("/graphql", {"query": "{foundationStatus}"}, session["accessToken"], expected=415, headers={"Content-Type": "text/plain"})
    checks += ["request_byte_limit", "content_type_guard"]
    from tenant_settings_assertions import exercise as exercise_settings
    checks += exercise_settings(gql, http, sql, login, single, restart)
    from notification_assertions import exercise as exercise_notifications
    checks += exercise_notifications(gql, http, sql, login, single, restart)
    return {"checks": checks, "count": len(checks)}
