package els.inuz.platform.notification.application;

import els.inuz.platform.core.contract.audit.AuditTrail;
import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.iam.contract.identity.CurrentUser;
import els.inuz.platform.iam.contract.identity.CurrentUserProvider;
import els.inuz.platform.notification.application.port.outbound.NotificationRepository;
import els.inuz.platform.notification.contract.delivery.Delivery;
import els.inuz.platform.notification.contract.delivery.InAppNotifications;
import els.inuz.platform.notification.contract.error.NotificationError;
import els.inuz.platform.notification.contract.inbox.NotificationView;
import els.inuz.platform.tenancy.contract.context.TenantContext;
import els.inuz.platform.tenancy.contract.transaction.TenantTransactions;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.util.*;

/** Authenticated own-inbox operations and trusted idempotent delivery with atomic audit writes. */
@Service
public final class InboxService implements InAppNotifications {
    /** Recipient-scoped persistence within the tenant boundary. */
    private final NotificationRepository repository;

    /** Fresh server-established actor, never a client-supplied recipient. */
    private final CurrentUserProvider users;

    /** Same-connection JPA/JDBC tenant boundary. */
    private final TenantTransactions transactions;

    /** Metadata-only audit writer in the same write transaction. */
    private final AuditTrail audit;

    /** Configured maximum page size; one look-ahead row stays within the integer range. */
    private final int maximum;

    /** Receives platform services without opening transactions or rendering messages. */
    public InboxService(
            NotificationRepository repository,
            CurrentUserProvider users,
            TenantTransactions transactions,
            AuditTrail audit,
            @Value("${inuz.graphql.max-page-size}") int maximum) {
        this.repository = repository;
        this.users = users;
        this.transactions = transactions;
        this.audit = audit;
        this.maximum = maximum;
    }

    /**
     * One descending inbox position; a cursor is not authorization evidence.
     *
     * @param cursor position bound to recipient, tenant and unread filter
     * @param node authorized message and receipt
     */
    public record Edge(String cursor, NotificationView node) {}

    /**
     * Forward page metadata computed using one look-ahead row.
     *
     * @param hasNextPage whether another matching row exists
     * @param endCursor last edge cursor, or null when no edge was returned
     */
    public record PageInfo(boolean hasNextPage, String endCursor) {}

    /**
     * Bounded descending page, not a snapshot across requests.
     *
     * @param edges immutable ordered results
     * @param pageInfo look-ahead metadata
     */
    public record Connection(List<Edge> edges, PageInfo pageInfo) {}

    /** Checks own-inbox read/acknowledgement permission before looking up a row. */
    private CurrentUser reader() {
        var user = users.required();
        user.require("notification:read");
        return user;
    }

    /** Returns an own message or null without revealing another recipient's row. */
    public NotificationView find(UUID id) {
        var user = reader();
        requireId(id);
        return transactions.read(user.tenantId(), () -> view(repository.find(id, user.id())));
    }

    /** Counts unread messages for the authenticated account and tenant. */
    public long unreadCount() {
        var user = reader();
        return transactions.read(user.tenantId(), () -> repository.unreadCount(user.id()));
    }

    /**
     * Lists newest UUIDv7 positions first; use a cursor with its original unread filter.
     *
     * @param first 0 through the configured maximum; 0 returns no edges
     * @param after prior cursor or null for the first page
     * @param unreadOnly whether to exclude acknowledged messages
     * @return a bounded own-inbox page
     */
    public Connection list(int first, String after, boolean unreadOnly) {
        var user = reader();
        if (first < 0 || first > maximum)
            throw new BusinessException(NotificationError.INVALID_INPUT);
        UUID start = after == null ? null : decode(after, user, unreadOnly);
        return transactions.read(
                user.tenantId(),
                () -> {
                    var rows = repository.list(user.id(), start, unreadOnly, first + 1);
                    var edges =
                            rows.stream()
                                    .limit(first)
                                    .map(
                                            row ->
                                                    new Edge(
                                                            encode(row.id(), user, unreadOnly),
                                                            view(row)))
                                    .toList();
                    return new Connection(
                            edges,
                            new PageInfo(
                                    rows.size() > first,
                                    edges.isEmpty() ? null : edges.getLast().cursor()));
                });
    }

    /**
     * Records the first read instant; repeat/concurrent calls preserve it. Reading permission
     * includes acknowledging one's own message, never changing its content.
     *
     * @param id notification identity, not a tenant/recipient selector
     * @return the own message with its first receipt
     */
    public NotificationView markRead(UUID id) {
        var user = reader();
        requireId(id);
        return transactions.write(
                user.tenantId(),
                () -> {
                    var result = repository.markRead(id, user.id());
                    if (result.row() == null)
                        throw new BusinessException(NotificationError.NOT_AVAILABLE);
                    if (result.changed())
                        audit.append(
                                UUID.randomUUID(),
                                user.tenantId(),
                                user.id(),
                                "notification.read",
                                id);
                    return view(result.row());
                });
    }

    /** {@inheritDoc} */
    public UUID deliver(Delivery delivery) {
        if (delivery == null) throw new BusinessException(NotificationError.INVALID_INPUT);
        String tenant = TenantContext.required();
        return transactions.write(
                tenant,
                () -> {
                    if (!repository.recipientExists(delivery.recipientId()))
                        throw new BusinessException(NotificationError.RECIPIENT_UNAVAILABLE);
                    var result = repository.deliver(delivery);
                    if (!sameSource(result.row().delivery(), delivery))
                        throw new BusinessException(NotificationError.CONFLICTING_DELIVERY);
                    if (result.changed())
                        audit.append(
                                UUID.randomUUID(),
                                tenant,
                                delivery.actorId(),
                                "notification.delivered",
                                result.row().id());
                    return result.row().id();
                });
    }

    /** Keeps source identity stable while allowing replay after a translation wording update. */
    private boolean sameSource(Delivery original, Delivery incoming) {
        return original.eventId().equals(incoming.eventId())
                && original.actorId().equals(incoming.actorId())
                && original.recipientId().equals(incoming.recipientId())
                && original.resourceId().equals(incoming.resourceId())
                && original.languageTag().equals(incoming.languageTag());
    }

    /** Builds a UTC view without internal source-event/actor identifiers. */
    private NotificationView view(NotificationRepository.Stored row) {
        if (row == null) return null;
        var d = row.delivery();
        return new NotificationView(
                row.id(),
                d.title(),
                d.body(),
                d.languageTag(),
                d.resourceId(),
                row.createdAt().withOffsetSameInstant(ZoneOffset.UTC),
                row.readAt() == null ? null : row.readAt().withOffsetSameInstant(ZoneOffset.UTC),
                row.readAt() != null);
    }

    /** Refuses missing IDs after checking the actor's permission. */
    private void requireId(UUID id) {
        if (id == null) throw new BusinessException(NotificationError.INVALID_INPUT);
    }

    /** Encodes selection scope and position; encoding never grants permission. */
    private String encode(UUID id, CurrentUser user, boolean unread) {
        String raw = "1\n" + user.tenantId() + "\n" + user.id() + "\n" + unread + "\n" + id;
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    /** Rejects malformed, noncanonical or differently scoped cursors before accessing a row. */
    private UUID decode(String cursor, CurrentUser user, boolean unread) {
        try {
            if (cursor.length() > 1024) throw new IllegalArgumentException();
            String raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            String[] parts = raw.split("\n", -1);
            if (parts.length != 5
                    || !parts[0].equals("1")
                    || !parts[1].equals(user.tenantId())
                    || !parts[2].equals(user.id().toString())
                    || !parts[3].equals(Boolean.toString(unread)))
                throw new IllegalArgumentException();
            UUID id = UUID.fromString(parts[4]);
            if (id.version() != 7 || !encode(id, user, unread).equals(cursor))
                throw new IllegalArgumentException();
            return id;
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(NotificationError.INVALID_CURSOR);
        }
    }
}
