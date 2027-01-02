"""Own-inbox checks for the disposable native PostgreSQL fixture only.

Called after the platform/settings checks. This fixture deliberately changes
roles, triggers, RLS and publication state; never run against a shared database.
All identities and content are synthetic, and the parent owns process cleanup.
"""
import concurrent.futures
import time
import uuid

# Public fields exclude internal actor/recipient/source-event identities.
FIELDS = "id title body languageTag resourceId createdAt readAt read"
# Query inputs never contain a tenant or recipient selector.
PAGE = "query($first:Int!,$after:String,$unread:Boolean!){notifications(first:$first,after:$after,unreadOnly:$unread){edges{cursor node{" + FIELDS + "}} pageInfo{hasNextPage endCursor}}}"
# Single-message lookup is nullable for absent and inaccessible identities.
READ = "query($id:ID!){notification(id:$id){" + FIELDS + "}}"
# Acknowledgement returns either a first receipt or safe business errors.
MARK = "mutation($id:ID!){markNotificationRead(input:{id:$id}){notification{" + FIELDS + "} userErrors{code message action}}}"
# Source creation exercises the real post-commit listener without a public send API.
CREATE = "mutation($title:String!){createSampleEntry(input:{title:$title,body:\"Synthetic entry body is not notification content\"}){entry{id} userErrors{code}}}"


def exercise(gql, http, sql, login, single, restart):
    """Check inbox API, durable delivery, locale, privacy, receipts, RLS and rollback.

    The helpers target only the parent's private fixture. Return completed check
    names; raise on any unexpected API, database or lifecycle behavior.
    """
    owner = login("owner-a", "tenant-a")["accessToken"]
    checks = []

    def page(selected=None, first=20, after=None, unread=False):
        """Fetch a scoped page and require no top-level GraphQL failure."""
        result = gql(PAGE, selected or owner, {"first": first, "after": after, "unread": unread})
        assert "errors" not in result, result
        return result["data"]["notifications"]

    def read(identity, selected=None, language="en"):
        """Read one nullable own view; read-request language must not translate stored content."""
        result = gql(READ, selected or owner, {"id": identity}, language)
        assert "errors" not in result, result
        return result["data"]["notification"]

    def mark(identity, selected=None):
        """Return the acknowledgement payload; policy failures remain available for assertions."""
        result = gql(MARK, selected or owner, {"id": identity})
        assert "errors" not in result, result
        return result["data"]["markNotificationRead"]

    def create(title, selected=None, language="en"):
        """Create a real synthetic entry and return its resource identity after commit."""
        result = gql(CREATE, selected or owner, {"title": title}, language)
        assert "errors" not in result, result
        payload = result["data"]["createSampleEntry"]
        assert not payload["userErrors"], payload
        return payload["entry"]["id"]

    def delivered(resource, selected=None):
        """Wait for asynchronous own-inbox delivery without assuming the HTTP request performed it."""
        for _ in range(100):
            for edge in page(selected)["edges"]:
                if edge["node"]["resourceId"] == resource:
                    return edge["node"]
            time.sleep(.1)
        raise AssertionError("Committed entry did not reach its recipient inbox")

    resource = create("notification-vi", language="vi-VN")
    first = delivered(resource)
    identity = first["id"]
    assert uuid.UUID(identity).version == 7
    assert first["languageTag"] == "vi" and first["title"] == "Đã tạo bản ghi mẫu"
    assert first["read"] is False and first["readAt"] is None
    assert "Synthetic entry body" not in first["body"]
    assert read(identity, language="en")["body"] == first["body"]
    assert sql("select serialized_event::jsonb->>'languageTag' from inuz.event_publication where serialized_event::jsonb->>'entryId'='" + resource + "';").stdout.strip() == "vi"
    checks += ["notification_async_delivery", "notification_selected_language", "notification_uuid_v7", "notification_excludes_entry_content"]

    initial = page(first=1)
    assert initial["edges"] and initial["pageInfo"]["endCursor"]
    cursor = initial["pageInfo"]["endCursor"]
    assert initial["edges"][0]["node"]["id"] not in [e["node"]["id"] for e in page(first=1, after=cursor)["edges"]]
    for variables in ({"first": -1, "after": None, "unread": False}, {"first": 101, "after": None, "unread": False}):
        assert gql(PAGE, owner, variables)["errors"][0]["extensions"]["code"] == "INUZ-NOTIFICATION-E0002"
    for variables in ({"first": 1, "after": cursor, "unread": True}, {"first": 1, "after": "invalid", "unread": False}):
        assert gql(PAGE, owner, variables)["errors"][0]["extensions"]["code"] == "INUZ-NOTIFICATION-E0003"
    checks += ["notification_keyset_pagination", "notification_cursor_filter_scope", "notification_page_bounds"]

    reader_id = http("/auth/register", {"username": "inbox-reader", "password": "Synthetic-inbox-reader-password-123"})["id"]
    http("/iam/members", {"userId": reader_id, "role": "viewer"}, owner)
    reader = http("/auth/login", {"username": "inbox-reader", "password": "Synthetic-inbox-reader-password-123", "tenantId": "tenant-a"})["accessToken"]
    assert not page(reader)["edges"] and read(identity, reader) is None
    assert mark(identity, reader)["userErrors"][0]["code"] == "INUZ-NOTIFICATION-E0001"
    assert gql(PAGE, reader, {"first": 1, "after": cursor, "unread": False})["errors"][0]["extensions"]["code"] == "INUZ-NOTIFICATION-E0003"
    assert sql("delete from inuz.iam_role_permission where tenant_id='tenant-a' and role_name='viewer' and permission='notification:read';").returncode == 0
    try:
        assert gql("{unreadNotificationCount}", reader)["errors"][0]["extensions"]["code"] == "INUZ-IAM-E0004"
        assert mark(identity, reader)["userErrors"][0]["code"] == "INUZ-IAM-E0004"
    finally:
        assert sql("insert into inuz.iam_role_permission values('tenant-a','viewer','notification:read') on conflict do nothing;").returncode == 0
    checks += ["notification_recipient_privacy", "notification_cursor_recipient_scope", "notification_live_permission_checks"]

    if not single:
        other = login("owner-b", "tenant-b")["accessToken"]
        assert read(identity, other) is None
        assert mark(identity, other)["userErrors"][0]["code"] == "INUZ-NOTIFICATION-E0001"
        assert gql(PAGE, other, {"first": 1, "after": cursor, "unread": False})["errors"][0]["extensions"]["code"] == "INUZ-NOTIFICATION-E0003"
        other_resource = create("notification-other-tenant", other)
        other_notice = delivered(other_resource, other)
        assert read(other_notice["id"]) is None
        checks += ["notification_tenant_privacy", "notification_cursor_tenant_scope"]

    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as workers:
        results = list(workers.map(lambda _: mark(identity), range(2)))
    assert all(not p["userErrors"] for p in results)
    acknowledged = results[0]["notification"]
    assert acknowledged["read"] and acknowledged["readAt"] == results[1]["notification"]["readAt"]
    assert mark(identity)["notification"]["readAt"] == acknowledged["readAt"]
    assert identity not in [e["node"]["id"] for e in page(unread=True)["edges"]]
    assert sql("select count(*) from inuz.audit_log where operation='notification.read' and resource_id='" + identity + "';").stdout.strip() == "1"
    assert sql("begin;select set_config('app.tenant_id','tenant-a',true);update inuz.in_app_notifications set read_at=null where id='" + identity + "';commit;", app=True).returncode != 0
    checks += ["notification_first_receipt", "notification_concurrent_receipts", "notification_unread_filter", "notification_receipt_cannot_be_cleared"]

    english_resource = create("notification-english-fallback", language="fr-FR")
    english = delivered(english_resource)
    assert english["languageTag"] == "en" and read(english["id"], language="vi-VN")["title"] == "Sample entry created"
    ddl = "CREATE FUNCTION inuz.fixture_notification_read_failure() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN RAISE EXCEPTION 'fixture notification audit failure'; RETURN NEW; END $$; CREATE TRIGGER fixture_notification_read_failure BEFORE INSERT ON inuz.audit_log FOR EACH ROW WHEN (NEW.operation='notification.read') EXECUTE FUNCTION inuz.fixture_notification_read_failure();"
    assert sql(ddl).returncode == 0
    try:
        assert "errors" in gql(MARK, owner, {"id": english["id"]})
        assert not read(english["id"])["read"]
        assert sql("select count(*) from inuz.audit_log where operation='notification.read' and resource_id='" + english["id"] + "';").stdout.strip() == "0"
    finally:
        assert sql("DROP TRIGGER fixture_notification_read_failure ON inuz.audit_log;DROP FUNCTION inuz.fixture_notification_read_failure();").returncode == 0
    english_receipt = mark(english["id"])["notification"]["readAt"]
    checks += ["notification_unsupported_language_fallback", "notification_read_and_audit_rollback"]

    ddl = "CREATE FUNCTION inuz.fixture_notification_delivery_failure() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN RAISE EXCEPTION 'fixture notification delivery failure'; RETURN NEW; END $$; CREATE TRIGGER fixture_notification_delivery_failure BEFORE INSERT ON inuz.audit_log FOR EACH ROW WHEN (NEW.operation='notification.delivered') EXECUTE FUNCTION inuz.fixture_notification_delivery_failure();"
    assert sql(ddl).returncode == 0
    try:
        failed_resource = create("notification-delivery-rollback")
        for _ in range(100):
            failed = sql("select count(*) from inuz.event_publication where serialized_event::jsonb->>'entryId'='" + failed_resource + "' and status='FAILED';").stdout.strip()
            if failed == "1": break
            time.sleep(.1)
        else: raise AssertionError("Expected failed durable inbox delivery was not recorded")
        assert sql("select count(*) from inuz.in_app_notifications where resource_id='" + failed_resource + "';").stdout.strip() == "0"
        assert sql("select count(*) from inuz.audit_log where operation='sample.entry.created' and resource_id='" + failed_resource + "';").stdout.strip() == "0"
        assert sql("select count(*) from inuz.sample_entry where id='" + failed_resource + "';").stdout.strip() == "1"
    finally:
        assert sql("DROP TRIGGER fixture_notification_delivery_failure ON inuz.audit_log;DROP FUNCTION inuz.fixture_notification_delivery_failure();").returncode == 0
    # Replay a legacy English payload and the failed delivery in one owned restart.
    assert sql("update inuz.event_publication set serialized_event=(serialized_event::jsonb-'languageTag')::text,completion_date=null,status='PUBLISHED' where serialized_event::jsonb->>'entryId'='" + english_resource + "';").returncode == 0
    restart()
    owner = login("owner-a", "tenant-a")["accessToken"]
    recovered = delivered(failed_resource)
    assert recovered["languageTag"] == "en"
    assert read(english["id"])["readAt"] == english_receipt
    assert sql("select count(*) from inuz.in_app_notifications where resource_id='" + english_resource + "';").stdout.strip() == "1"
    assert sql("select count(*) from inuz.audit_log where operation='notification.delivered' and resource_id='" + recovered["id"] + "';").stdout.strip() == "1"
    checks += ["notification_delivery_and_audit_rollback", "notification_recovery_after_restart", "notification_legacy_event_replay", "notification_replay_preserves_receipt"]

    assert sql("select count(*) from inuz.in_app_notifications;", app=True).stdout.strip() == "0"
    assert sql("begin;select set_config('app.tenant_id','tenant-a',true);select count(*) from inuz.in_app_notifications;commit;select count(*) from inuz.in_app_notifications;", app=True).stdout.splitlines()[-1] == "0"
    assert sql("begin;select set_config('app.tenant_id','tenant-a',true);update inuz.in_app_notifications set title='changed' where id='" + identity + "';commit;", app=True).returncode != 0
    assert sql("delete from inuz.in_app_notifications;", app=True).returncode != 0
    assert sql("truncate inuz.in_app_notifications;", app=True).returncode != 0
    unread = gql("{unreadNotificationCount}", owner)["data"]["unreadNotificationCount"]
    expected = sql("select count(*) from inuz.in_app_notifications where read_at is null and recipient_id=(select recipient_id from inuz.in_app_notifications where id='" + identity + "');").stdout.strip()
    assert unread == int(expected)
    checks += ["notification_rls_and_scope_cleanup", "notification_content_immutable_for_runtime", "notification_no_delete", "notification_unread_count"]

    assert sql("alter table inuz.in_app_notifications disable row level security;").returncode == 0
    try: http("/graphql", {"query": "{unreadNotificationCount}"}, owner, expected=503)
    finally: assert sql("alter table inuz.in_app_notifications enable row level security;").returncode == 0
    assert sql("alter table inuz.in_app_notifications rename to fixture_notification_unavailable;").returncode == 0
    try: http("/graphql", {"query": "{unreadNotificationCount}"}, owner, expected=503)
    finally: assert sql("alter table inuz.fixture_notification_unavailable rename to in_app_notifications;").returncode == 0
    assert read(identity)["read"]
    checks += ["notification_rls_loss_rejects_work", "notification_missing_table_rejects_work"]
    return checks
