package els.inuz.platform.notification.adapter.persistence;

import els.inuz.platform.notification.application.port.outbound.NotificationRepository;
import els.inuz.platform.notification.contract.delivery.Delivery;
import els.inuz.platform.tenancy.contract.context.TenantContext;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.OffsetDateTime;
import java.util.*;

/** Explicit tenant/recipient predicates share the transaction connection protected by RLS. */
@Repository
class JdbcNotificationRepositoryAdapter implements NotificationRepository {
    /** Explicit columns prevent schema additions from entering API-facing records accidentally. */
    private static final String COLUMNS =
            "id,event_id,actor_id,recipient_id,resource_id,title,body,language_tag,created_at,read_at";

    /** Maps immutable content and the nullable receipt without applying translations. */
    private static final RowMapper<Stored> ROW =
            (r, n) ->
                    new Stored(
                            r.getObject("id", UUID.class),
                            new Delivery(
                                    r.getObject("event_id", UUID.class),
                                    r.getObject("actor_id", UUID.class),
                                    r.getObject("recipient_id", UUID.class),
                                    r.getObject("resource_id", UUID.class),
                                    r.getString("title"),
                                    r.getString("body"),
                                    r.getString("language_tag")),
                            r.getObject("created_at", OffsetDateTime.class),
                            r.getObject("read_at", OffsetDateTime.class));

    /** Transaction-participating JDBC access; no independent connection or commit. */
    private final JdbcTemplate jdbc;

    /** Receives the shared DataSource's template. */
    JdbcNotificationRepositoryAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Refuses calls without a trusted/authenticated active tenant transaction. */
    private String tenant() {
        if (!TransactionSynchronizationManager.isActualTransactionActive())
            throw new IllegalStateException("Notification access requires an active transaction");
        return TenantContext.required();
    }

    /** {@inheritDoc} */
    public boolean recipientExists(UUID recipient) {
        return Boolean.TRUE.equals(
                jdbc.queryForObject(
                        "select exists(select 1 from iam_membership where tenant_id=? and"
                                + " user_id=?)",
                        Boolean.class,
                        tenant(),
                        recipient));
    }

    /** {@inheritDoc} */
    public Change deliver(Delivery d) {
        String tenant = tenant();
        var rows =
                jdbc.query(
                        "insert into"
                            + " in_app_notifications(id,tenant_id,event_id,actor_id,recipient_id,resource_id,title,body,language_tag)"
                            + " values(uuidv7(),?,?,?,?,?,?,?,?) on"
                            + " conflict(tenant_id,event_id,recipient_id) do nothing returning "
                                + COLUMNS,
                        ROW,
                        tenant,
                        d.eventId(),
                        d.actorId(),
                        d.recipientId(),
                        d.resourceId(),
                        d.title(),
                        d.body(),
                        d.languageTag());
        if (!rows.isEmpty()) return new Change(rows.getFirst(), true);
        var previous =
                jdbc.query(
                        "select "
                                + COLUMNS
                                + " from in_app_notifications where tenant_id=? and event_id=? and"
                                + " recipient_id=?",
                        ROW,
                        tenant,
                        d.eventId(),
                        d.recipientId());
        if (previous.isEmpty())
            throw new IllegalStateException("Conflicting notification row was not visible");
        return new Change(previous.getFirst(), false);
    }

    /** {@inheritDoc} */
    public Stored find(UUID id, UUID recipient) {
        var rows =
                jdbc.query(
                        "select "
                                + COLUMNS
                                + " from in_app_notifications where tenant_id=? and recipient_id=?"
                                + " and id=?",
                        ROW,
                        tenant(),
                        recipient,
                        id);
        return rows.isEmpty() ? null : rows.getFirst();
    }

    /** {@inheritDoc} */
    public List<Stored> list(UUID recipient, UUID after, boolean unreadOnly, int limit) {
        return jdbc.query(
                "select "
                        + COLUMNS
                        + " from in_app_notifications where tenant_id=? and recipient_id=? and"
                        + " (?=false or read_at is null) and (?::uuid is null or id<?::uuid) order"
                        + " by id desc limit ?",
                ROW,
                tenant(),
                recipient,
                unreadOnly,
                after,
                after,
                limit);
    }

    /** {@inheritDoc} */
    public long unreadCount(UUID recipient) {
        return Objects.requireNonNull(
                jdbc.queryForObject(
                        "select count(*) from in_app_notifications where tenant_id=? and"
                                + " recipient_id=? and read_at is null",
                        Long.class,
                        tenant(),
                        recipient));
    }

    /** {@inheritDoc} */
    public Change markRead(UUID id, UUID recipient) {
        var rows =
                jdbc.query(
                        "update in_app_notifications set read_at=statement_timestamp() where"
                                + " tenant_id=? and recipient_id=? and id=? and read_at is null"
                                + " returning "
                                + COLUMNS,
                        ROW,
                        tenant(),
                        recipient,
                        id);
        return rows.isEmpty()
                ? new Change(find(id, recipient), false)
                : new Change(rows.getFirst(), true);
    }
}
